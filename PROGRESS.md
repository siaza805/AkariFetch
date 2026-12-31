# AkariFetch progress

Updated at every milestone so work can resume after an interruption.

## Status
| # | Milestone | State |
|---|---|---|
| 1 | Toolchain + upstream build | done |
| 2 | Baseline benchmark | done |
| 3 | Rebrand, GPL credit, CI | done (44 Kotlin + 14 Python tests, github/fdroid/izzy release build, emulator smoke 3/3; pushed e69fedab) |
| 4 | Blood hybrid core (ARM64, API 28+) with Kotlin fallback | code pushed; host parity 20,011/0; next: device test on emulator (CorePipelineTest) |
| 5 | Bug fixes and performance, with regression tests | output handling fixed (c3afe8e9); LogDao, RuntimeManager startup still open |
| 6 | After-benchmark, regression, final CI | not started |

## Baseline (upstream 1903dfd5, x86_64 release, API 34 emulator, home screen, 15 runs)
- cold start median 734 ms (683-836)
- CPU in first 10 s median 820 ms (760-840)
- PSS median 57,885 KB (57,671-61,013)
- APK x86_64 67,977,115 B; arm64-v8a 71,469,325 B; universal 220,804,905 B

## Environment (local machine)
- Work dir ~/Projects/akarifetch-work: tools/jdk17, tools/blood (v0.0.28), bench/, probe/
- `JAVA_HOME=~/Projects/akarifetch-work/tools/jdk17 ANDROID_HOME=~/Android/Sdk sh ./gradlew testGithubDebugUnitTest assembleGithubRelease`
- Python tests: `python3 -m unittest discover -s app/src/test/python`
- Emulator: AVD `akari34`; benchmark: `bench/benchmark.sh <apk> <package> <runs>`

## Kept on purpose
Plugin package ids `com.deniscerri.ytdl.*`, ytdlnis-packages repo, DB name, backup id (import compatibility), upstream credits.

## Bugs / performance targets found (confirm with a test before fixing)
- StreamProcessExtractor: byte-by-byte read; output silently cut at 500k chars; last unterminated line dropped; regexes run twice per line.
- StreamGobbler: unbounded per-char StringBuffer.
- LogDao.updateLog: rewrites the whole log on every line; DownloadWorker launches a coroutine per line.
- RuntimeManager: hashes every asset and re-links directories on every launch.

## Blood core
- Sources: native/akari (Blood), native/akari_jni.c; `./native/build.sh` puts arm64 .so files in app/src/main/jniLibs (gitignored)
- `./native/parity.sh` after the Kotlin unit tests compares Blood with KotlinLineParser
- Device test: `python3 -m http.server 8765` in a folder with a 6 MiB sample.bin, install the debug + androidTest APKs, `adb shell am instrument -w -e class net.akiwave.akarifetch.CorePipelineTest net.akiwave.akarifetch.test/androidx.test.runner.AndroidJUnitRunner`
