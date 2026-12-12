# Operation Quicksilver · Performance observatory

Application baseline: [Tempered Steel `4bc28a9`](https://github.com/ShamelesAbyss/Ferrum-Forge/commit/4bc28a97f9eb95518da7a620af693663b02bed84). This measurement-only change does not alter production code, candidate or published APKs, signing, dependencies, artwork, or memorials.

## Host editor baseline

Run from the repository root after populating the locked Android build's Gradle cache:

```sh
GRADLE_USER_HOME="$HOME/.gradle" bash tools/perf/run-editor-host.sh > editor.csv
```

The script compiles the unmodified application editor implementation with the pinned Kotlin and Compose artifacts already in the Gradle cache. Host Linux x86-64, OpenJDK 21.0.13.1, JVM heap 256–512 MiB, one process, 50 warm-ups and 120 timed operations per workload and metric; median and nearest-rank p95. Synthetic Rust source has repeated functions, nested comments, raw strings, and Unicode; 5,347, 52,799 and 397,399 UTF-16 code units. Keep the same JVM, fixture, and host; compare multiple isolated runs before deciding whether a change helps. These timings are not Android typing, input-to-frame, or device GPU measurements.

[Measured host samples, aggregated](host-baseline-4bc28a9.csv). Search and replacement use the same literal, case-insensitive paths used by Forge. The delimiter metric is the editor's pure input transform only. “Highlight unchanged” feeds the same annotated source; “highlight after edit” alternates two sources differing at a single character. These probes intentionally exclude input dispatch, composition, layout, and drawing.

## Android capture

CI runs the baseline capture on the Quicksilver branch only: use the same API 36 x86-64 emulator and the existing checked CI-only signed APK. The tool compares the exact installed standalone APK bytes before collecting 12 force-stopped starts and 12 background resumes. Use `LaunchState` where Android emits it; label absent/unexpected states as unknown, not as hot or cold. These iterations establish process-cold startup, not cold disk-cache startup. Warm process-retained activity recreation is separate and was not measured in the first capture. The output includes the installed base APK length, raw startup frame data, background CPU snapshot and foreground/background memory snapshots. Keep captures sensitive if the device has other apps installed; system CPU data contains process names. Do not compare emulator numbers to the Pixel.

For a dedicated device with an already-installed and matching standalone test APK:

```sh
ANDROID_SERIAL=DEVICE bash tools/perf/capture-android.sh physical /path/to/same.apk new-output-directory
```

The script force-stops only Ferrum Forge, briefly sends Home, and resets app frame counters; it does not install, clear data, change settings, or use a production key.

## Outstanding M1

- Validate and aggregate actual CI emulator captures. Add warm startup with activity recreation, not a relabeled hot resume.
- Drive fixed typing, scrolling and project/file switches for input-to-frame and frame timing. Preserve raw traces with runtime, refresh rate, fixture and sample count; don't infer percentiles from a single FPS counter.
- Measure real WASI validation/load/run and cancellation separately, plus GC and sustained idle CPU. Current memory and CPU snapshots are not sustained measurements, and base APK bytes exclude installed app data.
- Record a Pixel cover/unfolded acceptance run separately once hardware is available. No claimed battery, startup or UI performance gains yet.

## First verified emulator baseline

[API 36 x86-64 Android CI run 48918325128](https://github.com/ShamelesAbyss/Ferrum-Forge/actions/runs/48918325128) passed the full emulator suite and captured the exact CI-only signed APK (11,440,769 bytes, SHA-256 `ae937ae4198cf7593d2caa0e03f122d633e1f8bb094150e607c711893d7ec363`). Android identified all 12 force-stopped launches as cold. Its `TotalTime` had a median of 1,050 ms and p95 of 1,278 ms; raw samples: 1072, 988, 958, 1108, 1257, 943, 1062, 967, 952, 1038, 1170, 1278 ms. Only two of 12 resume attempts were identified as HOT with a `TotalTime` (663 and 463 ms); the other ten were unclassified, so no hot percentile is reported. Warm startup, sustained frame timing, and battery performance remain unmeasured. Startup-only frame counters are not editor jank evidence.

Foreground/background snapshots were 41,292/40,727 KiB PSS and 168,188/168,468 KiB RSS. These are Android process snapshots, not a Java heap profile or physical Pixel readings.


## Mercury: first measured changes

Reuse the last highlighted result if text **and annotations** are unchanged. A text edit still invalidates tokenization; a style-only change rebuilds the highlighted output using the cached tokens. The extra retained data is bounded to one highlighted document per transformation instance. Ordinary typing now exits before comparing unchanged prefixes and suffixes; delimiter, selection and IME guards are preserved.

Three sequential JVM runs for each revision with the same enhanced harness and workloads, 50 warm-ups and 120 observations per operation per run. Table values are the median of the three run medians and the median of the three run p95s. See [both sets of CSVs](mercury/). Large fixture: 397,399 UTF-16 code units.

| Operation | Before median / p95 | After median / p95 |
| --- | ---: | ---: |
| Unchanged highlight, same annotated input | 1176.235 / 3245.469 µs | 0.090 / 0.091 µs |
| Ordinary input transform | 7.161 / 7.301 µs | 0.140 / 0.151 µs |
| Highlight after a text edit | 4.108 / 6.850 ms | 3.771 / 6.717 ms |
| Delimiter input transform | 5.701 / 7.299 ms | 5.638 / 8.240 ms |


The unchanged-highlight measurement is the cached same-object fast path, not whole-frame timing. The post-edit change still scans the full source; these runs do not establish a reliable improvement there. The JVM editor suite passed 23 tests, including two added regressions for annotation and text invalidation, offset stability, and preserving edit checks. Android verification is tracked on the PR.

## Controlled Android UI and WASI probes

On the Quicksilver branch, the existing API 36 test suite opts into extra observations in the existing project/editor and execution tests. The CI APK and production sources are unchanged by these probes.

- Open the app-private project once and record click-to-editor-semantics time. Alternate two already-open tabs 12 times and verify each exact file before recording click-to-asserted-source time.
- Load a fixed ~80-function document, edit it through Compose's test input, and check the complete expected source after each of 16 insertions. Record test input-to-semantics latency separately from Android Window frame duration. Neither includes physical keyboard dispatch, and frame duration is not input-to-photon; record refresh rate and lost listener callbacks with the data.
- Record ART's process GC count delta over that editor observation window. It is not a sustained GC frequency.
- Execute the pinned real Rust `smoke` and `nonzero` WASI modules via the same application executor: five warm-ups and 30 measured runs per fixture, checking exit status and smoke output. This wall time includes dispatch, validation, JNI loading, instantiation, execution and result delivery. It does not isolate any individual native stage. No sandbox or execution settings changed.

The emulator artifact includes raw `validation-logcat/quicksilver-baseline/instrumentation-metrics.txt`. Rows carry operation, zero-based sample index, workload size (UTF-16 units for editor operations; module bytes for WASI), and elapsed ns. Frame rows carry no workload size and use 0. Use medians and nearest-rank p95 over complete multi-sample groups only; a single project open is a smoke observation.

### First measured emulator interaction and execution baseline

[Android CI run 48923928294](https://github.com/ShamelesAbyss/Ferrum-Forge/actions/runs/48923928294) produced [these observation files](emulator-b0f7705/) on API 36 x86-64 at 60 Hz. In this run, the 16 synthetic text inputs took 172.0 ms median / 239.3 ms p95 to reach readable Compose semantics, including test framework waits. Seventeen observed Window frames were 34.7 ms median / 51.5 ms p95 (zero listener callbacks reported dropped; that is not the dropped-frame rate). The 12 tab changes took 166.7 ms median / 200.4 ms p95 to confirm exact source, including test-driver overhead. The single project opening was 280.2 ms and not a percentile. ART reported nine collections during the edit observation window; this is not an idle GC rate. The WASI smoke module took 49.9 ms median / 51.6 ms p95 through the complete app executor; the nonzero-exit fixture took 47.2 ms / 48.8 ms (30 samples each). These are reference observations, not comparisons against an earlier identical instrumentation run, and not Pixel performance.

Startup capture now inserts a one-second settle after Home and requests a separate retained-process activity launch. A warm result only counts when Android explicitly reports WARM and the process ID is unchanged. Do not combine this changed protocol with prior resume samples.

### Mercury / Velocity: one shared line count

Previously the editor and status label independently ran the line sequence, including on cursor-only recomposition. Both now share one count remembered by source. The allocation-free scan preserves empty input, trailing blank lines, CRLF and lone CR/LF. The 24-test JVM editor suite passed, including exhaustive short CR/LF/text mixtures.

Median of three JVM run medians and run p95s, 120 observations per operation each. Original column measures one pass of the previous Kotlin operation, not both previous call sites. This does not measure Compose layout or painting.

| Fixture | Original median / p95 | Scan median / p95 |
| --- | ---: | ---: |
| small | 18.38 / 45.71 µs | 39.52 / 61.95 µs |
| medium | 67.82 / 129.28 µs | 16.35 / 37.35 µs |
| large | 258.43 / 370.16 µs | 122.01 / 166.12 µs |

The small scanning median was worse and varied by run; this result does not show an improvement on small changed buffers. Cursor-only recomposition avoids the scan independently of that comparison. [Per-run CSVs](line-count/). The large host stress workload exceeds the current 256 KiB editor limit and is not a supported on-device file-size claim. The emulator editing fixture is separate.

### Crucible: debug-only WAMR stage timing

The Quicksilver emulator suite can now record copy, preflight, setup (runtime/thread environment, pipes and readers), load, instantiate, execute (including watchdog lifecycle), and cleanup separately. The trace begins after size and limit guards, and ends before Java result allocation and UTF-8 decoding. Stages are monotonic wall times, not CPU times; module size groups can include other fixtures of the same size. The parser checks that phases sum to total and that the run contains enough completed observations.

CMake compiles these markers only in Debug, and the test explicitly enables and restores the diagnostic log property on the isolated CI emulator. Output contains sizes and timings only, no source, WASI stdout/stderr, credentials, or paths. No timings are exposed in the release app. Validation, interpreter configuration, timeouts, cancellation and resource limits are unchanged. The in-app execution benchmark still reports dispatch-to-result wall time separately.

#### Measured WAMR stage baseline and copy experiment

[Exact Android run 48926788550](https://github.com/ShamelesAbyss/Ferrum-Forge/actions/runs/48926788550) passed all 37 emulator tests and captured numerical timing for the two main ~2 MiB module groups. Median copy/ownership setup was 12.0–13.0 ms, greater than load (2.6–3.3 ms), instantiation (3.4 ms) or guest execution (0.19–0.25 ms). The larger group's copy tail was noisy (p95 220.5 ms). The median across the whole JNI stage record was 18.9–20.7 ms; dispatch-to-result smoke was 31.3 ms median. These are different intervals. [Baseline CSVs](crucible-dffc86e/) preserve all groups.

The next copy path keeps an independent, size-bounded native buffer and still copies the entire Java array. It removes only the redundant zero-fill before the JNI copy; it neither pins Java memory nor caches or reuses guest bytes. Allocation failure returns an error, and no uninitialized buffer is passed to the scanner or runtime if JNI fails. A regression asserts the caller's bytes remain unchanged. The interpreter, validation and limits are unchanged. The same emulator stages will verify whether this improves the copy median and tail; no gain is claimed yet.

The retained-process startup capture also worked: [line-count validation](https://github.com/ShamelesAbyss/Ferrum-Forge/actions/runs/48925881578) observed 12 valid launches of each type; median/p95 was cold 1269/1369 ms, warm 301/445 ms, and hot 100/155 ms. The subsequent instrumentation-only run recorded 1011/1141, 364/456, and 113/196 ms respectively. These are separate emulator runs, not evidence of a startup improvement.

#### First after-run for the private WASI copy

[Android CI run 48930850359](https://github.com/ShamelesAbyss/Ferrum-Forge/actions/runs/48930850359), based on the new owning buffer, passed all 37 emulator tests. The two identical module-size groups had copy medians of 0.145 and 1.378 ms, versus 11.998 and 13.036 ms before. Smoke dispatch-to-result median was 9.40 ms versus 31.26 ms. The larger copy group's p95 still reached 24.67 ms. [After-run CSVs](crucible-b978fb2/) capture exact counts and values. This is one before/after emulator pair, not a physical-device result or guarantee; repeat on comparable runners before generalizing. The APK equality job was separately blocked by Maven Central rate limiting, not an observed APK mismatch.

A repeat measurement with identical production code at [e80b3e4's green Android run](https://github.com/ShamelesAbyss/Ferrum-Forge/actions/runs/48932605991) produced 0.181 and 1.389 ms copy medians, and a 9.31 ms smoke dispatch-to-result median. [Repeat CSVs](crucible-e80b3e4/) keep runner variance visible. The exact commit also passed [cross-run APK equality](https://github.com/ShamelesAbyss/Ferrum-Forge/actions/runs/48932606076). Neither run needed the pinned Maven fallback. Repeat observations support the median improvement on this emulator fixture, not a physical-device estimate.

### Featherweight / Emberlight: idle baseline protocol

Bellatrix currently uses a one-shot reaction to each answer, not a perpetual animation loop. Before changing its lifecycle, the Quicksilver emulator now records three 10-second idle windows for each of: Bellatrix visible after UI settles; Academy visible with Bellatrix absent from semantics; and Bellatrix still selected with the Activity stopped. The last condition is the stopped-Activity lifecycle under instrumentation, not a claim about Android app freezing or background policies.

The measurement thread sleeps between readings. It captures delta process CPU time per elapsed wall time (100% = one core), process PSS and native/Dalvik PSS snapshots, and ART collections if available. Do not derive battery savings, track absolute device RAM use from PSS alone, or compare this debug test against the signed startup snapshot. The opted-in run writes raw idle windows and `idle-summary.csv`; the parser requires three complete windows for every state.

[Android CI run 48935117315](https://github.com/ShamelesAbyss/Ferrum-Forge/actions/runs/48935117315) passed all 37 emulator tests. [The nine idle observations](idle-7ec1029/) show median CPU of 0.060% of one core with Bellatrix visible, 0.010% on Academy, and 0.000% recorded with the Activity stopped. A zero at this sampling resolution does not mean no work ever occurred. Median final process PSS was 133872, 135123 and 131746 KiB respectively; these are debug-process observations during the instrumentation suite, not clean launch measurements. ART recorded one collection in the three Bellatrix-visible windows and none in the others. This does not support a sustained-animation bottleneck or a battery-savings claim, so artwork and reaction behavior remain unchanged.

### Performance regression checks

The opted-in API 36 run fails if controlled samples are missing or malformed. For the two pinned WASI module-size groups it also checks an 8 ms median private-copy budget. The budget sits between three observed after-runs (both groups below 2 ms) and the pre-fix run (both above 11 ms). A single slower hosted emulator raises a warning, not an automatic merge veto. Re-run unchanged on the same runner class and image before treating the warning as a regression. For a comparable repeat run:

```sh
python3 tools/perf/check-wasi-copy.py path/to/device.txt path/to/wasi-stages.csv --strict
```

A mismatched environment or missing fixture is an invalid comparison, not a passing benchmark. Re-establish the baseline if the fixture source, locked toolchain, image or measurement protocol changes. p95, startup, Compose, editor input and idle results remain observations, not timing gates; hosted-runner variation is visible in the recorded evidence.

### Featherweight: untouched draft on return to Academy

The first screen needs the lesson catalog, so delaying it would only move work
onto the foreground path. Draft reads already use the I/O dispatcher. One
candidate for eliminating early disk work is the debounce observer: setting
`draftLoaded` after a successful read arms the same autosave used for user edits,
even if Academy stays open. The opt-in emulator suite observes three independent
Activity launches with a synthetic existing draft and no editor interaction. A
changed inode records an atomic replacement, not merely a timestamp tick; the
fixture asserts the resulting bytes are identical and restores its original
state. The raw fields are observation index, replacement flag (1 or 0), and
elapsed nanoseconds after Activity resume. This is not process cold startup,
filesystem latency in isolation, or a throughput metric.

The measurement-only [Android run 48945302284](https://github.com/ShamelesAbyss/Ferrum-Forge/actions/runs/48945302284)
observed a byte-identical atomic replacement on all three launches, 303–403 ms
after the Activity resumed. The new guard only skips the untouched initial
draft. The first real edit clears the guard before the debounce, so returning
to the original text after an edit still saves. Restored Activity state is
not eligible for the skip; it may contain pending edits. Manual saves and
project save paths are unchanged. The after-run checks both the idle file
identity and the persistence of edited and then restored text.

[Exact Android run 48947266261](https://github.com/ShamelesAbyss/Ferrum-Forge/actions/runs/48947266261)
passed 39 instrumented tests. Three independent resumed Academy launches
recorded **zero** replacements within the same 2 s observation windows, versus
three replacements before. The edit-and-revert test persisted both source
changes. [After-run rows](featherweight-c09aa7f/draft-writes.csv) retain the
flags and window lengths. This reduces unnecessary disk writes on opening
Academy, not a measured cold-launch latency improvement.

### Release handoff: what the performance work established

| Milestone | Evidence and decision |
| --- | --- |
| Observatory | Fixed-workload editor, startup, frame, WASI, memory and idle captures. The editor-to-semantics measurement includes test harness waits. |
| Mercury | Removed repeated unchanged highlight work and the unnecessary normal input scan. Changed-text lexing still scans the document; a rope or incremental lexer remains a separate experiment. |
| Velocity | Shared one cached line count between editor and status, preserving line endings. No display frame-rate gain is claimed from this change. |
| Crucible | Removed a redundant native zero-fill while keeping the private copy, validation, interpreter and resource bounds. Repeated same-workload emulator measurements support the median improvement. |
| Featherweight | Observed and eliminated the untouched draft rewrite. Only existing draft hydration qualifies for the skip; real changes, pending restored state and explicit saves retain their behavior. |
| Emberlight | The mascot already used a short answer reaction, not an infinite loop. Idle measurements did not justify changing it; no thermal or battery savings are claimed. |
| Physical foldable | The owner tried the isolated build and approved its appearance. The [Pixel protocol](PIXEL_FOLD_ACCEPTANCE.md) remains available for measured hinge, IME, frame and thermal acceptance; these were not certified here. |
| Regression checks | Repeatable fixtures, recorded traces and a pinned WASI copy budget. Timing noise is advisory for a single hosted run; malformed or absent evidence fails the probe. |
| Distribution | The frozen catalog candidate and published Ignition stay available. Quicksilver retains the same production package ID, owner certificate, dependency locks and native ABI/alignment requirements. |
| Integration | Track the source, exact upgrade smoke, published bytes and certificate through the versioned workflow and release assets. The preview uses a deliberately different package and key. |

No offline compiler, JIT, additional services, or new runtime dependencies
were added. A source-built on-device Rust compiler remains separate work.
