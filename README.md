# AkariFetch

Android media downloader built on yt-dlp and FFmpeg, with a Kotlin UI and a small native core written in [Blood](https://github.com/anomalyco/blood).

- Package name: `net.akiwave.akarifetch`
- Android 7.0+ (the Blood core runs on ARM64 with Android 9+; every other device uses the Kotlin implementation)

## Credits and license

AkariFetch is a modified version of [YTDLnis](https://github.com/deniscerri/ytdlnis) by **Denis Çerri** and its
contributors. The complete upstream commit history is kept in this repository. The original README translations
in [`docs/`](docs/) and the [`CHANGELOG`](CHANGELOG.md) describe the upstream app. The app icon is still the
upstream artwork. AkariFetch is not affiliated with or endorsed by the upstream authors.

Downloader packages are still fetched from the upstream
[ytdlnis-packages](https://github.com/deniscerri/ytdlnis-packages) repository.

Licensed under [GPL-3.0](LICENSE), the same license as YTDLnis.

Modifications started 2026-12-31: new name and package, Blood hybrid core, bug fixes and performance work.

## Build

```sh
./gradlew testGithubDebugUnitTest assembleGithubRelease
```

Requires JDK 17 and the Android SDK (platform 36).
