cmake_minimum_required(VERSION 3.22.1)
project(ferrum_wasi LANGUAGES C CXX ASM)

include(FetchContent)

if(ANDROID_ABI STREQUAL "arm64-v8a")
    set(WAMR_BUILD_TARGET "AARCH64")
elseif(ANDROID_ABI STREQUAL "x86_64")
    set(WAMR_BUILD_TARGET "X86_64")
else()
    message(FATAL_ERROR "Ferrum Forge packages only arm64-v8a and x86_64, got ${ANDROID_ABI}")
endif()

FetchContent_Declare(
    wamr_source
    GIT_REPOSITORY https://github.com/bytecodealliance/wasm-micro-runtime.git
    GIT_TAG 0fa421193212b3fb45c7f59ec53662cc2851fcc7
    GIT_SHALLOW FALSE
    GIT_PROGRESS TRUE
)
FetchContent_GetProperties(wamr_source)
if(NOT wamr_source_POPULATED)
    FetchContent_Populate(wamr_source)
endif()

set(WAMR_ROOT_DIR "${wamr_source_SOURCE_DIR}")
set(IWASM_DIR "${WAMR_ROOT_DIR}/core/iwasm")
set(SHARED_DIR "${WAMR_ROOT_DIR}/core/shared")
set(WAMR_BUILD_PLATFORM "android")
set(WAMR_BUILD_INTERP 1)
set(WAMR_BUILD_FAST_INTERP 1)
# Use WAMR's explicit software bounds checks rather than installing guest
# fault handlers in the same process as Android ART.
set(WAMR_DISABLE_HW_BOUND_CHECK 1)
set(WAMR_BUILD_AOT 0)
set(WAMR_BUILD_JIT 0)
set(WAMR_BUILD_FAST_JIT 0)
set(WAMR_BUILD_LIBC_BUILTIN 1)
set(WAMR_BUILD_LIBC_WASI 1)
set(WAMR_BUILD_MULTI_MODULE 0)
set(WAMR_BUILD_LIB_PTHREAD 0)
set(WAMR_BUILD_LIB_WASI_THREADS 0)
# The interpreter checks host cancellation flags on loops and branches
# through this manager. Guest thread APIs and shared memories remain off.
set(WAMR_BUILD_THREAD_MGR 1)
set(WAMR_BUILD_SHARED_MEMORY 0)
set(WAMR_BUILD_SIMD 0)
# Pinned Rust's wasm32-wasip1 standard library uses reference-types encoding
# for indirect calls. Preflight still bounds or rejects table declarations.
set(WAMR_BUILD_REF_TYPES 1)

include("${WAMR_ROOT_DIR}/build-scripts/runtime_lib.cmake")

add_library(ferrum_wamr STATIC ${WAMR_RUNTIME_LIB_SOURCE})
set_target_properties(ferrum_wamr PROPERTIES POSITION_INDEPENDENT_CODE ON)
target_include_directories(ferrum_wamr PUBLIC "${IWASM_DIR}/include")

add_library(ferrum_wasi SHARED ferrum_wasi_jni.cpp)
target_compile_features(ferrum_wasi PRIVATE cxx_std_17)
# CI may opt into numerical WASI timing traces in the debug variant only.
target_compile_definitions(ferrum_wasi PRIVATE "$<$<CONFIG:Debug>:FERRUM_WASI_PROFILE=1>")
target_compile_options(ferrum_wasi PRIVATE -Wall -Wextra -Wformat -Wformat-security)
target_include_directories(ferrum_wasi PRIVATE "${IWASM_DIR}/include")
target_link_libraries(ferrum_wasi PRIVATE ferrum_wamr log android dl m)

# NDK r27 requires explicit 16 KiB ELF page alignment for newer Android devices.
target_link_options(ferrum_wasi PRIVATE "-Wl,-z,max-page-size=16384" "-Wl,-z,common-page-size=16384")

if(CMAKE_BUILD_TYPE STREQUAL "Release")
    target_compile_options(ferrum_wasi PRIVATE -O2 -fvisibility=hidden)
endif()

# Strip host paths from Clang debug info and macro expansions so stripped
# native build IDs do not leak or depend on the checkout location.
foreach(target ferrum_wamr ferrum_wasi)
    target_compile_options(${target} PRIVATE
        "-ffile-prefix-map=${CMAKE_CURRENT_SOURCE_DIR}=/src/ferrum"
        "-ffile-prefix-map=${CMAKE_CURRENT_BINARY_DIR}=/build/ferrum"
        "-ffile-prefix-map=${CMAKE_SYSROOT}=/android-sysroot"
        "-ffile-prefix-map=${WAMR_ROOT_DIR}=/src/wamr"
    )
endforeach()

option(FERRUM_REPRODUCIBLE_RELEASE "Exclude native debug paths before the distribution link" OFF)
if(FERRUM_REPRODUCIBLE_RELEASE)
    # CMake spells external and fetched ASM inputs differently. Suppress only
    # WAMR assembly debug info here, then omit non-runtime debug sections at the
    # release link so they cannot influence the generated ELF build ID.
    # The debug Android variant still retains native debugger information.
    target_compile_options(ferrum_wamr PRIVATE "$<$<COMPILE_LANGUAGE:ASM>:-g0>")
    target_link_options(ferrum_wasi PRIVATE "-Wl,--strip-debug")
endif()
