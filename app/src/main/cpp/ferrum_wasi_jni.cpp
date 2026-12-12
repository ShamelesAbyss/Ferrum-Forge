#include <jni.h>
#include <wasm_export.h>

#include <algorithm>
#include <atomic>
#include <cerrno>
#include <chrono>
#include <condition_variable>
#include <cstdint>
#include <cstdlib>
#include <cstring>
#include <limits>
#include <memory>
#include <mutex>
#include <new>
#include <fcntl.h>
#include <string>
#include <thread>

#include <unistd.h>

#if defined(FERRUM_WASI_PROFILE)
#include <android/log.h>
#include <sys/system_properties.h>
#endif

namespace {
constexpr size_t kMaxModuleBytes = 16U * 1024U * 1024U;
constexpr uint32_t kMaxTableElements = 65536U;
constexpr uint32_t kMaxUnboundedTableInitialElements = kMaxTableElements / 2U;
constexpr uint32_t kMaxVectorEntries = 16384U;
constexpr jint kMaxOutputBytes = 64 * 1024;
constexpr jint kMaxMemoryPages = 2048;  // 128 MiB of linear memory.
constexpr jlong kMaxTimeoutMs = 120000;
constexpr uint32_t kStackBytes = 512U * 1024U;
constexpr uint32_t kHostHeapBytes = 8U * 1024U * 1024U;

std::once_flag g_initOnce;
bool g_runtimeReady = false;
std::string g_initError;
std::mutex g_runMutex;
std::mutex g_activeMutex;
wasm_module_inst_t g_activeInstance = nullptr;
jlong g_activeRunId = 0;
jlong g_lastCompletedRunId = 0;
jlong g_pendingCancellationRunId = 0;
std::atomic<jlong> g_cancelledRunId{0};
jclass g_resultClass = nullptr;
jmethodID g_resultConstructor = nullptr;

#if defined(FERRUM_WASI_PROFILE)
class WasiRunProfile {
public:
    WasiRunProfile() {
        char value[PROP_VALUE_MAX] = {};
        enabled = __system_property_get("log.tag.FerrumWasiPerf", value) > 0
                  && std::strcmp(value, "INFO") == 0;
        if (enabled) start = previous = Clock::now();
    }

    void mark(size_t index) {
        if (!enabled) return;
        const auto now = Clock::now();
        elapsed[index] = std::chrono::duration_cast<std::chrono::nanoseconds>(now - previous).count();
        previous = now;
    }

    void report(jint moduleBytes, bool hasExitCode) const {
        if (!enabled || !hasExitCode) return;
        const auto total = std::chrono::duration_cast<std::chrono::nanoseconds>(previous - start).count();
        __android_log_print(ANDROID_LOG_INFO, "FerrumWasiPerf",
                            "wasi_stages,%d,%lld,%lld,%lld,%lld,%lld,%lld,%lld,%lld",
                            moduleBytes, elapsed[0], elapsed[1], elapsed[2], elapsed[3],
                            elapsed[4], elapsed[5], elapsed[6], static_cast<long long>(total));
    }

private:
    using Clock = std::chrono::steady_clock;
    bool enabled = false;
    Clock::time_point start{};
    Clock::time_point previous{};
    long long elapsed[7]{};
};
#define FERRUM_PROFILE_START() WasiRunProfile profile
#define FERRUM_PROFILE_MARK(index) profile.mark(index)
#define FERRUM_PROFILE_REPORT(bytes, success) profile.report(bytes, success)
#else
#define FERRUM_PROFILE_START() ((void)0)
#define FERRUM_PROFILE_MARK(index) ((void)0)
#define FERRUM_PROFILE_REPORT(bytes, success) ((void)0)
#endif

struct Capture {
    explicit Capture(size_t limit) : maxBytes(limit) {}
    size_t maxBytes;
    std::string bytes;
    bool truncated = false;
};

struct WasmPreflight {
    bool valid = false;
    uint32_t initialMemoryPages = 0;
    std::string error;
};

bool readU32Leb(const uint8_t*& cursor, const uint8_t* end, uint32_t* value) {
    uint32_t result = 0;
    for (uint32_t shift = 0; shift < 35; shift += 7) {
        if (cursor == end) return false;
        const uint8_t byte = *cursor++;
        if (shift == 28 && (byte & 0xf0U) != 0) return false;
        result |= static_cast<uint32_t>(byte & 0x7fU) << shift;
        if ((byte & 0x80U) == 0) {
            *value = result;
            return true;
        }
    }
    return false;
}

bool skipBytes(const uint8_t*& cursor, const uint8_t* end, uint32_t count) {
    if (static_cast<size_t>(end - cursor) < count) return false;
    cursor += count;
    return true;
}

bool readName(const uint8_t*& cursor, const uint8_t* end, std::string* name) {
    uint32_t length = 0;
    if (!readU32Leb(cursor, end, &length) ||
        static_cast<size_t>(end - cursor) < length) return false;
    name->assign(reinterpret_cast<const char*>(cursor), length);
    cursor += length;
    return true;
}

bool scanVectorCount(const uint8_t* cursor, const uint8_t* end,
                     uint32_t* count, uint32_t maximum = kMaxVectorEntries) {
    return readU32Leb(cursor, end, count) && *count <= maximum;
}

bool readLimits(const uint8_t*& cursor, const uint8_t* end, uint32_t* minimum) {
    uint32_t flags = 0;
    if (!readU32Leb(cursor, end, &flags) || (flags & ~7U) != 0) return false;
    // Threads and memory64 are deliberately not enabled in this interpreter build.
    if ((flags & 2U) != 0 || (flags & 4U) != 0) return false;
    if (!readU32Leb(cursor, end, minimum)) return false;
    if ((flags & 1U) != 0) {
        uint32_t maximum = 0;
        if (!readU32Leb(cursor, end, &maximum) || maximum < *minimum) return false;
    }
    return true;
}

bool scanImportSection(const uint8_t* cursor, const uint8_t* end,
                       uint32_t* memoryCount, uint32_t* initialMemoryPages,
                       uint32_t* importedFunctionCount, bool* hasBlockingPoll) {
    uint32_t count = 0;
    if (!readU32Leb(cursor, end, &count) || count > kMaxVectorEntries) return false;
    for (uint32_t i = 0; i < count; ++i) {
        std::string moduleName;
        std::string fieldName;
        if (!readName(cursor, end, &moduleName) ||
            !readName(cursor, end, &fieldName) || cursor == end) return false;
        const uint8_t kind = *cursor++;
        uint32_t index = 0;
        switch (kind) {
            case 0:  // function
                if (!readU32Leb(cursor, end, &index) ||
                    ++(*importedFunctionCount) > kMaxVectorEntries) return false;
                if (moduleName == "wasi_snapshot_preview1" && fieldName == "poll_oneoff")
                    *hasBlockingPoll = true;
                break;
            case 1:  // table
                // Imported tables can allocate independently of linear memory.
                return false;
            case 2:  // memory
                if (++(*memoryCount) > 1U ||
                    !readLimits(cursor, end, initialMemoryPages)) return false;
                break;
            case 3:  // global
                if (!skipBytes(cursor, end, 2)) return false;
                break;
            case 4:  // exception tag
                if (!skipBytes(cursor, end, 1) || !readU32Leb(cursor, end, &index)) return false;
                break;
            default:
                return false;
        }
    }
    return cursor == end;
}

bool scanMemorySection(const uint8_t* cursor, const uint8_t* end,
                       uint32_t* memoryCount, uint32_t* initialMemoryPages) {
    uint32_t count = 0;
    if (!readU32Leb(cursor, end, &count) || count > 1U ||
        *memoryCount + count > 1U) return false;
    for (uint32_t i = 0; i < count; ++i) {
        ++(*memoryCount);
        if (!readLimits(cursor, end, initialMemoryPages)) return false;
    }
    return cursor == end;
}

bool scanTableSection(const uint8_t* cursor, const uint8_t* end) {
    uint32_t count = 0;
    if (!readU32Leb(cursor, end, &count) || count > 1U) return false;
    for (uint32_t i = 0; i < count; ++i) {
        if (cursor == end) return false;
        const uint8_t elementType = *cursor++;
        if (elementType != 0x70U && elementType != 0x6fU) return false;
        uint32_t flags = 0;
        uint32_t minimum = 0;
        if (!readU32Leb(cursor, end, &flags) || (flags & ~1U) != 0 ||
            !readU32Leb(cursor, end, &minimum) || minimum > kMaxTableElements) return false;
        if ((flags & 1U) != 0) {
            uint32_t maximum = 0;
            if (!readU32Leb(cursor, end, &maximum) || maximum < minimum ||
                maximum > kMaxTableElements) return false;
        } else if (minimum > kMaxUnboundedTableInitialElements) {
            // WAMR defaults an omitted maximum to max(2 * initial, 1024).
            return false;
        }
    }
    return cursor == end;
}

WasmPreflight inspectWasm(const uint8_t* bytes, size_t size, uint32_t maxMemoryPages) {
    WasmPreflight result;
    if (size < 8 || bytes[0] != 0x00 || bytes[1] != 0x61 ||
        bytes[2] != 0x73 || bytes[3] != 0x6d || bytes[4] != 0x01 ||
        bytes[5] != 0x00 || bytes[6] != 0x00 || bytes[7] != 0x00) {
        result.error = "Input is not a WebAssembly 1.0 module.";
        return result;
    }
    const uint8_t* cursor = bytes + 8;
    const uint8_t* end = bytes + size;
    uint32_t memoryCount = 0;
    uint32_t importedFunctionCount = 0;
    uint32_t definedFunctionCount = 0;
    uint32_t codeBodyCount = 0;
    bool hasBlockingPoll = false;
    bool seenSections[13] = {};
    uint32_t previousRank = 0;
    while (cursor < end) {
        const uint8_t sectionId = *cursor++;
        uint32_t sectionSize = 0;
        if (!readU32Leb(cursor, end, &sectionSize) ||
            static_cast<size_t>(end - cursor) < sectionSize) {
            result.error = "WASM section bounds are invalid.";
            return result;
        }
        const uint8_t* sectionEnd = cursor + sectionSize;
        if (sectionId > 12U) {
            result.error = "WASM section ID is unsupported.";
            return result;
        }
        if (sectionId != 0U) {
            const uint32_t rank = sectionId == 12U ? 10U :
                                  sectionId >= 10U ? sectionId + 1U : sectionId;
            if (seenSections[sectionId] || rank < previousRank) {
                result.error = "WASM sections are duplicated or out of order.";
                return result;
            }
            seenSections[sectionId] = true;
            previousRank = rank;
        }
        if (sectionId == 8) {
            result.error = "WASM start sections are rejected because their execution cannot be safely bounded.";
            return result;
        }
        if (sectionId == 1) {
            uint32_t typeCount = 0;
            if (!scanVectorCount(cursor, sectionEnd, &typeCount)) {
                result.error = "WASM type count exceeds the supported limit.";
                return result;
            }
        }
        if (sectionId == 2 && !scanImportSection(cursor, sectionEnd, &memoryCount,
                                                 &result.initialMemoryPages,
                                                 &importedFunctionCount, &hasBlockingPoll)) {
            result.error = "WASM imports or memory declarations use unsupported limits.";
            return result;
        }
        if (sectionId == 3 &&
            (!scanVectorCount(cursor, sectionEnd, &definedFunctionCount) ||
             importedFunctionCount + definedFunctionCount > kMaxVectorEntries)) {
            result.error = "WASM function count exceeds the supported limit.";
            return result;
        }
        if (sectionId == 6 || sectionId == 7 || sectionId == 9 ||
            sectionId == 11 || sectionId == 12) {
            uint32_t vectorCount = 0;
            const uint32_t limit = sectionId == 9 || sectionId == 11
                                       ? 4096U : kMaxVectorEntries;
            if (!scanVectorCount(cursor, sectionEnd, &vectorCount, limit)) {
                result.error = "WASM section vector exceeds the supported count limit.";
                return result;
            }
        }
        if (sectionId == 10 &&
            (!scanVectorCount(cursor, sectionEnd, &codeBodyCount) ||
             codeBodyCount != definedFunctionCount)) {
            result.error = "WASM code body count is unsupported or mismatched.";
            return result;
        }
        if (sectionId == 5 && !scanMemorySection(cursor, sectionEnd, &memoryCount,
                                                 &result.initialMemoryPages)) {
            result.error = "WASM memory declarations are malformed or unsupported.";
            return result;
        }
        if (sectionId == 4 && !scanTableSection(cursor, sectionEnd)) {
            result.error = "WASM table declarations exceed the supported limits.";
            return result;
        }
        cursor = sectionEnd;
    }
    if (hasBlockingPoll) {
        result.error = "WASI poll_oneoff is rejected because this runtime cannot safely interrupt blocking waits.";
        return result;
    }
    if (result.initialMemoryPages > maxMemoryPages) {
        result.error = "WASM initial memory exceeds the requested memory limit.";
        return result;
    }
    result.valid = true;
    return result;
}

bool registerRun(jlong runId) {
    std::lock_guard<std::mutex> lock(g_activeMutex);
    if (runId <= 0 || g_activeRunId != 0 || runId <= g_lastCompletedRunId) return false;
    g_activeRunId = runId;
    if (g_pendingCancellationRunId == runId) {
        g_cancelledRunId.store(runId);
        g_pendingCancellationRunId = 0;
    } else {
        g_cancelledRunId.store(0);
    }
    return true;
}

bool isCancelled(jlong runId) {
    return g_cancelledRunId.load() == runId;
}

void completeRun(jlong runId) {
    std::lock_guard<std::mutex> lock(g_activeMutex);
    if (g_activeRunId != runId) return;
    g_activeInstance = nullptr;
    g_activeRunId = 0;
    g_lastCompletedRunId = std::max(g_lastCompletedRunId, runId);
    if (g_pendingCancellationRunId <= g_lastCompletedRunId) g_pendingCancellationRunId = 0;
    if (g_cancelledRunId.load() == runId) g_cancelledRunId.store(0);
}

class RunRegistration {
public:
    explicit RunRegistration(jlong runId) : runId_(runId) {}
    ~RunRegistration() { completeRun(runId_); }
    RunRegistration(const RunRegistration&) = delete;
    RunRegistration& operator=(const RunRegistration&) = delete;
private:
    jlong runId_;
};

void drainPipe(int fd, Capture* capture) {
    char buffer[4096];
    for (;;) {
        const ssize_t count = read(fd, buffer, sizeof(buffer));
        if (count == 0) break;
        if (count < 0) {
            if (errno == EINTR) continue;
            break;
        }
        const size_t remaining = capture->bytes.size() < capture->maxBytes
                                     ? capture->maxBytes - capture->bytes.size()
                                     : 0;
        const size_t keep = std::min(remaining, static_cast<size_t>(count));
        if (keep > 0) capture->bytes.append(buffer, keep);
        if (keep < static_cast<size_t>(count)) capture->truncated = true;
    }
    close(fd);
}

jbyteArray toByteArray(JNIEnv* env, const std::string& value) {
    if (value.size() > static_cast<size_t>(std::numeric_limits<jsize>::max())) return nullptr;
    jbyteArray array = env->NewByteArray(static_cast<jsize>(value.size()));
    if (array != nullptr && !value.empty()) {
        env->SetByteArrayRegion(array, 0, static_cast<jsize>(value.size()),
                                reinterpret_cast<const jbyte*>(value.data()));
    }
    return array;
}

jstring toJString(JNIEnv* env, const std::string& value) {
    if (value.empty()) return nullptr;
    return env->NewStringUTF(value.c_str());
}

void initializeRuntime() {
    RuntimeInitArgs args;
    std::memset(&args, 0, sizeof(args));
#if WASM_ENABLE_GLOBAL_HEAP_POOL == 0
    args.mem_alloc_type = Alloc_With_Allocator;
    args.mem_alloc_option.allocator.malloc_func = reinterpret_cast<void*>(malloc);
    args.mem_alloc_option.allocator.realloc_func = reinterpret_cast<void*>(realloc);
    args.mem_alloc_option.allocator.free_func = reinterpret_cast<void*>(free);
#endif
    g_runtimeReady = wasm_runtime_full_init(&args);
    if (!g_runtimeReady) g_initError = "WAMR runtime initialization failed.";
}

jobject makeResult(JNIEnv* env, const std::string& stdoutBytes,
                   const std::string& stderrBytes, jint exitCode,
                   jboolean hasExitCode, const std::string& error,
                   jboolean truncated, jboolean timedOut, jboolean cancelled) {
    jbyteArray outArray = toByteArray(env, stdoutBytes);
    jbyteArray errArray = toByteArray(env, stderrBytes);
    jstring errorString = toJString(env, error);
    if (outArray == nullptr || errArray == nullptr || env->ExceptionCheck()) {
        return nullptr;
    }
    jobject result = env->NewObject(g_resultClass, g_resultConstructor, outArray,
                                    errArray, exitCode, hasExitCode, errorString,
                                    truncated, timedOut, cancelled);
    env->DeleteLocalRef(outArray);
    env->DeleteLocalRef(errArray);
    if (errorString != nullptr) env->DeleteLocalRef(errorString);
    return result;
}

jobject nativeRun(JNIEnv* env, jobject, jlong runId, jbyteArray moduleBytes,
                  jlong timeoutMs, jint maxOutputBytes, jint maxMemoryPages) {
    if (runId <= 0) {
        return makeResult(env, "", "", -1, JNI_FALSE, "Invalid execution identifier.",
                          JNI_FALSE, JNI_FALSE, JNI_FALSE);
    }
    std::unique_lock<std::mutex> runLock(g_runMutex, std::try_to_lock);
    if (!runLock.owns_lock()) {
        return makeResult(env, "", "", -1, JNI_FALSE,
                          "Another local run is already active.", JNI_FALSE,
                          JNI_FALSE, JNI_FALSE);
    }
    if (!registerRun(runId)) {
        return makeResult(env, "", "", -1, JNI_FALSE,
                          "Execution identifier was reused or another run is active.",
                          JNI_FALSE, JNI_FALSE, JNI_FALSE);
    }
    RunRegistration registration(runId);

    if (moduleBytes == nullptr) {
        return makeResult(env, "", "", -1, JNI_FALSE, "WASM module is missing.",
                          JNI_FALSE, JNI_FALSE, isCancelled(runId) ? JNI_TRUE : JNI_FALSE);
    }
    const jsize moduleSize = env->GetArrayLength(moduleBytes);
    if (moduleSize <= 0 || static_cast<size_t>(moduleSize) > kMaxModuleBytes) {
        return makeResult(env, "", "", -1, JNI_FALSE,
                          "WASM module must be between 1 byte and 16 MiB.",
                          JNI_FALSE, JNI_FALSE, JNI_FALSE);
    }
    if (maxMemoryPages <= 0 || maxMemoryPages > kMaxMemoryPages) {
        return makeResult(env, "", "", -1, JNI_FALSE,
                          "Memory limit must be between 1 and 2048 WASM pages.",
                          JNI_FALSE, JNI_FALSE, JNI_FALSE);
    }
    FERRUM_PROFILE_START();
    const auto byteCount = static_cast<size_t>(moduleSize);
    // JNI initializes the entire owned buffer before preflight. Avoid zero-filling
    // it first, but never pin a Java array for guest execution or lend it to WAMR.
    std::unique_ptr<uint8_t[]> wasm(new (std::nothrow) uint8_t[byteCount]);
    if (wasm == nullptr) {
        return makeResult(env, "", "", -1, JNI_FALSE, "Could not copy the WASM module.",
                          JNI_FALSE, JNI_FALSE, JNI_FALSE);
    }
    env->GetByteArrayRegion(moduleBytes, 0, moduleSize,
                            reinterpret_cast<jbyte*>(wasm.get()));
    if (env->ExceptionCheck()) return nullptr;

    FERRUM_PROFILE_MARK(0);
    const WasmPreflight preflight = inspectWasm(wasm.get(), byteCount, static_cast<uint32_t>(maxMemoryPages));
    FERRUM_PROFILE_MARK(1);
    if (!preflight.valid) {
        return makeResult(env, "", "", -1, JNI_FALSE, preflight.error,
                          JNI_FALSE, JNI_FALSE, JNI_FALSE);
    }
    if (isCancelled(runId)) {
        return makeResult(env, "", "", -1, JNI_FALSE, "Execution was cancelled.",
                          JNI_FALSE, JNI_FALSE, JNI_TRUE);
    }

    std::call_once(g_initOnce, initializeRuntime);
    if (!g_runtimeReady) {
        return makeResult(env, "", "", -1, JNI_FALSE, g_initError,
                          JNI_FALSE, JNI_FALSE, JNI_FALSE);
    }
    bool threadEnvInitialized = false;
    if (!wasm_runtime_thread_env_inited()) {
        if (!wasm_runtime_init_thread_env()) {
            return makeResult(env, "", "", -1, JNI_FALSE,
                              "WAMR could not initialize this execution thread.",
                              JNI_FALSE, JNI_FALSE, JNI_FALSE);
        }
        threadEnvInitialized = true;
    }

    const size_t totalOutputLimit = static_cast<size_t>(std::clamp<jint>(
        maxOutputBytes, 1024, kMaxOutputBytes));
    const size_t streamLimit = totalOutputLimit / 2;
    Capture stdoutCapture(streamLimit);
    Capture stderrCapture(streamLimit);
    int stdoutPipe[2] = {-1, -1};
    int stderrPipe[2] = {-1, -1};
    const int stdinFd = open("/dev/null", O_RDONLY | O_CLOEXEC);
    if (stdinFd < 0 || pipe(stdoutPipe) != 0 || pipe(stderrPipe) != 0) {
        if (stdinFd >= 0) close(stdinFd);
        if (stdoutPipe[0] >= 0) close(stdoutPipe[0]);
        if (stdoutPipe[1] >= 0) close(stdoutPipe[1]);
        if (stderrPipe[0] >= 0) close(stderrPipe[0]);
        if (stderrPipe[1] >= 0) close(stderrPipe[1]);
        if (threadEnvInitialized) wasm_runtime_destroy_thread_env();
        return makeResult(env, "", "", -1, JNI_FALSE,
                          "Could not create bounded WASI output pipes.",
                          JNI_FALSE, JNI_FALSE, JNI_FALSE);
    }
    std::thread stdoutReader(drainPipe, stdoutPipe[0], &stdoutCapture);
    std::thread stderrReader(drainPipe, stderrPipe[0], &stderrCapture);
    FERRUM_PROFILE_MARK(2);

    std::string error;
    char errorBuffer[512] = {0};
    wasm_module_t module = nullptr;
    wasm_module_inst_t instance = nullptr;
    bool executed = false;
    jint exitCode = -1;
    bool hasExitCode = false;
    bool timedOut = false;

    if (isCancelled(runId)) {
        error = "Execution was cancelled.";
    } else {
        module = wasm_runtime_load(wasm.get(), static_cast<uint32_t>(byteCount),
                                   errorBuffer, sizeof(errorBuffer));
        FERRUM_PROFILE_MARK(3);
        if (module == nullptr) {
            error = errorBuffer[0] ? errorBuffer : "WAMR rejected the WASM module.";
        } else if (isCancelled(runId)) {
            error = "Execution was cancelled.";
        } else {
            const char* envVars[1] = {nullptr};
            char arg0[] = "ferrum-forge";
            char* argv[] = {arg0};
            // The WASI process has no filesystem preopens, environment, or live stdin.
            wasm_runtime_set_wasi_args_ex(module, nullptr, 0, nullptr, 0,
                                          envVars, 0, argv, 1, stdinFd,
                                          stdoutPipe[1], stderrPipe[1]);

            InstantiationArgs args = {};
            args.default_stack_size = kStackBytes;
            args.host_managed_heap_size = kHostHeapBytes;
            args.max_memory_pages = static_cast<uint32_t>(maxMemoryPages);
            instance = wasm_runtime_instantiate_ex(module, &args, errorBuffer,
                                                    sizeof(errorBuffer));
            FERRUM_PROFILE_MARK(4);
            if (instance == nullptr) {
                error = errorBuffer[0] ? errorBuffer : "WAMR could not instantiate the module.";
            } else {
                {
                    std::lock_guard<std::mutex> activeLock(g_activeMutex);
                    if (g_activeRunId == runId) g_activeInstance = instance;
                }
                if (isCancelled(runId)) {
                    error = "Execution was cancelled.";
                } else {
                    std::mutex watchdogMutex;
                    std::condition_variable watchdogCv;
                    bool finished = false;
                    const jlong boundedTimeout = std::clamp<jlong>(timeoutMs, 1000,
                                                                    kMaxTimeoutMs);
                    std::thread watchdog([&] {
                        std::unique_lock<std::mutex> lock(watchdogMutex);
                        if (!watchdogCv.wait_for(lock,
                                                 std::chrono::milliseconds(boundedTimeout),
                                                 [&] { return finished; })) {
                            timedOut = true;
                            std::lock_guard<std::mutex> activeLock(g_activeMutex);
                            if (g_activeRunId == runId && g_activeInstance != nullptr)
                                wasm_runtime_terminate(g_activeInstance);
                        }
                    });

                    executed = wasm_application_execute_main(instance, 0, nullptr);
                    {
                        std::lock_guard<std::mutex> lock(watchdogMutex);
                        finished = true;
                    }
                    watchdogCv.notify_one();
                    watchdog.join();
                    exitCode = static_cast<jint>(wasm_runtime_get_wasi_exit_code(instance));
                    hasExitCode = executed && !timedOut && !isCancelled(runId);
                    FERRUM_PROFILE_MARK(5);
                    if (!executed) {
                        const char* exception = wasm_runtime_get_exception(instance);
                        if (timedOut) error = "Execution stopped at the time limit.";
                        else if (isCancelled(runId)) error = "Execution was cancelled.";
                        else if (exception != nullptr && exception[0] != '\0') error = exception;
                        else error = "WAMR trapped while running the WASI module.";
                    }
                }
            }
        }
    }
    if (instance != nullptr) {
        // Cancellation may arrive after publishing the instance but before the
        // invocation starts. Revoke the shared pointer under the same lock
        // nativeCancel uses before deallocating in every path.
        {
            std::lock_guard<std::mutex> activeLock(g_activeMutex);
            if (g_activeRunId == runId) g_activeInstance = nullptr;
        }
        wasm_runtime_deinstantiate(instance);
    }
    // A cancellation immediately after loading still owns the loaded module.
    if (module != nullptr) wasm_runtime_unload(module);

    close(stdoutPipe[1]);
    close(stderrPipe[1]);
    close(stdinFd);
    stdoutReader.join();
    stderrReader.join();
    if (threadEnvInitialized) wasm_runtime_destroy_thread_env();
    FERRUM_PROFILE_MARK(6);
    FERRUM_PROFILE_REPORT(moduleSize, hasExitCode);

    const bool truncated = stdoutCapture.truncated || stderrCapture.truncated;
    const bool cancelled = isCancelled(runId);
    if (cancelled && error.empty()) error = "Execution was cancelled.";
    return makeResult(env, stdoutCapture.bytes, stderrCapture.bytes, exitCode,
                      hasExitCode ? JNI_TRUE : JNI_FALSE, error,
                      truncated ? JNI_TRUE : JNI_FALSE,
                      timedOut ? JNI_TRUE : JNI_FALSE,
                      cancelled ? JNI_TRUE : JNI_FALSE);
}

void nativeCancel(JNIEnv*, jobject, jlong runId) {
    if (runId <= 0) return;
    std::lock_guard<std::mutex> activeLock(g_activeMutex);
    if (g_activeRunId == runId) {
        g_cancelledRunId.store(runId);
        if (g_activeInstance != nullptr) wasm_runtime_terminate(g_activeInstance);
    } else if (runId > g_lastCompletedRunId) {
        // Covers cancellation between the Kotlin worker's start check and JNI entry.
        g_pendingCancellationRunId = runId;
    }
}

}  // namespace

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void*) {
    JNIEnv* env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK)
        return JNI_ERR;
    jclass nativeClass = env->FindClass(
        "com/shamelessabyss/ferrumforge/execution/WamrNative");
    if (nativeClass == nullptr) return JNI_ERR;
    JNINativeMethod methods[] = {
        {const_cast<char*>("run"), const_cast<char*>(
             "(J[BJII)Lcom/shamelessabyss/ferrumforge/execution/WasiNativeRunResult;"),
         reinterpret_cast<void*>(nativeRun)},
        {const_cast<char*>("cancel"), const_cast<char*>("(J)V"),
         reinterpret_cast<void*>(nativeCancel)},
    };
    if (env->RegisterNatives(nativeClass, methods,
                             sizeof(methods) / sizeof(methods[0])) != JNI_OK)
        return JNI_ERR;
    jclass resultClass = env->FindClass(
        "com/shamelessabyss/ferrumforge/execution/WasiNativeRunResult");
    if (resultClass == nullptr) return JNI_ERR;
    g_resultClass = static_cast<jclass>(env->NewGlobalRef(resultClass));
    g_resultConstructor = env->GetMethodID(
        resultClass, "<init>", "([B[BIZLjava/lang/String;ZZZ)V");
    env->DeleteLocalRef(resultClass);
    if (g_resultClass == nullptr || g_resultConstructor == nullptr) return JNI_ERR;
    return JNI_VERSION_1_6;
}
