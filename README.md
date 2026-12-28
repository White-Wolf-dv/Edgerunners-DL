<div align="center">

<img src="https://img.shields.io/badge/SYS%20%2F%2F%20NC--DL-EDGERUNNERS%20DL-fcee0a?style=for-the-badge&labelColor=07080d" alt="edgerunners DL" />

# edgerunners DL

**Standalone Android YouTube downloader powered by on-device `yt-dlp` + `FFmpeg`, wrapped in a Cyberpunk: Edgerunners tactical HUD.**

[![Android](https://img.shields.io/badge/Android-7.0%2B%20(API%2024--35)-00f0ff?style=flat-square&labelColor=0e121a)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1-fcee0a?style=flat-square&labelColor=0e121a)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-00ff9f?style=flat-square&labelColor=0e121a)](https://developer.android.com/compose)
[![yt-dlp](https://img.shields.io/badge/youtubedl--android-0.18.1-ff2a5f?style=flat-square&labelColor=0e121a)](https://github.com/junkfood02/youtubedl-android)
[![Build](https://img.shields.io/badge/CI-GitHub%20Actions-00f0ff?style=flat-square&labelColor=0e121a)](.github/workflows/build-apk.yml)

<br />

No PC server. No ads. No trackers. Just share a link and pull the stream.

</div>

---

## Features

- **100% On-Device** — Runs `yt-dlp` and `FFmpeg` natively inside the APK via [`youtubedl-android`](https://github.com/junkfood02/youtubedl-android). No companion server required.
- **Share Directly from YouTube** — Share any video, Short, or YouTube Music link to **edgerunners DL**, or paste straight from your clipboard.
- **Full Video Quality Matrix** — Inspect and download up to `8K / 4K / 2K / 1080p60 / 720p / 480p / 360p / 240p / 144p` with codec badges (`AV1`, `VP9`, `H.264`, `HEVC`), `FPS`, `HDR` indicators, and estimated file sizes.
- **Containers & Subtitles** — Pick `MP4` (prioritizes `H.264/AAC` for universal playback), raw `MKV`, or `WEBM`, plus a custom subtitle picker sheet.
- **Pro Audio Extraction** — Export `MP3 (320 / 192 / 128 kbps)`, `M4A (AAC)`, `OPUS`, `FLAC`, or `WAV` with optional embedded cover art and metadata.
- **Background Queue & Notifications** — Downloads keep running via a foreground service with live progress, cancel, retry, open, and share actions.
- **Clean Public Storage** — Saves directly to `Downloads/EdgerunnersDL/Video` and `Downloads/EdgerunnersDL/Audio` using `MediaStore` (zero broad storage permissions on Android 10+).
- **Built-in `yt-dlp` Updater** — Keep extraction working straight from the Settings drawer.
- **Cyberpunk Tactical HUD** — Dual themes (**Night City** dark / **Corp Light**), 45° chamfered geometry, animated grid, CRT scanlines, Sandevistan sweep transitions, chromatic title glitch, 20-segment VU progress meter, manual `FX` toggle, and automatic respect for system reduced-motion settings.

---

## How It Works

```mermaid
flowchart LR
    YT["YouTube / Shorts / Music"] --> APP["edgerunners DL (Compose HUD)"]
    APP --> ENG["On-Device yt-dlp + FFmpeg"]
    ENG --> SVC["Foreground Download Service"]
    SVC --> OUT["Downloads/EdgerunnersDL"]
```

---

## Privacy & Scope

- **Non-DRM Only** — Explicitly refuses DRM-protected streams and content.
- **Strict URL Allowlist** — Accepts single-video links from `youtube.com`, `youtu.be`, `m.youtube.com`, and `music.youtube.com` (`--no-playlist`).
- **Private by Default** — No browser cookies, no accounts, no analytics, no external CDN fonts.

---

## Build APK with GitHub Actions

This repo ships with a ready-to-run CI workflow ([`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml)) — no local JDK or Android Studio needed.

1. Fork or push this repo to GitHub on `main` (or trigger **Build Android APK** manually from the **Actions** tab).
2. Wait for unit tests (`testDebugUnitTest`) and the R8-minified release build (`assembleRelease`) to finish.
3. Download **`EdgerunnersDL-v1.0.0-Release-APK`** from the run's **Artifacts** and install it on your phone (`arm64-v8a` / `armeabi-v7a`).

> **Note:** Release builds are currently signed with the debug keystore so GitHub Actions outputs an immediately installable APK. Plug in your own keystore via GitHub Secrets before publishing publicly.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin `2.1.0` |
| **UI & Motion** | Jetpack Compose (`BOM 2024.12.01`), Material 3, `graphicsLayer` + `drawWithCache` |
| **Architecture** | MVVM + UDF (`StateFlow`, `collectAsStateWithLifecycle`) |
| **Media Engine** | `io.github.junkfood02.youtubedl-android:0.18.1` (`library` + `ffmpeg`) |
| **Images & Prefs** | Coil Compose `2.7.0`, DataStore Preferences `1.1.1` |
| **Build & CI** | AGP `8.7.3`, Gradle `8.10.2`, JDK `17`, GitHub Actions |

---

## Companion Project

Looking for the desktop Chrome extension? Check out **PulseFetch** (`youtube-DL-cyberpunk`) for Chrome MV3 + local Python server.

---

## Disclaimer

This app is intended for personal, offline viewing of public non-DRM content (educational videos, Creative Commons media, or your own uploads). It does not bypass DRM, paywalls, or access controls. Please respect creators' rights and platform terms of service.

## License

MIT — © [White-Wolf-dv](https://github.com/White-Wolf-dv)
