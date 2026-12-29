<div align="center">
  <img src="https://img.shields.io/badge/SYS%20%2F%2F%20NC--DL-EDGERUNNERS%20DL-fcee0a?style=for-the-badge&labelColor=07080d" alt="edgerunners DL" />
  <h1>edgerunners DL</h1>
  <p>
    <strong>Standalone Android YouTube downloader powered by on-device <code>yt-dlp</code> + <code>FFmpeg</code>.</strong><br />
    Pull public non-DRM videos up to 8K/4K/1080p60 HDR and studio audio (MP3/M4A/OPUS/FLAC/WAV) straight to your phone — wrapped in a Cyberpunk: Edgerunners tactical HUD with zero PC server required.
  </p>

  <p>
    <img src="https://img.shields.io/badge/Android-v1.0.0-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android v1.0.0" />
    <img src="https://img.shields.io/badge/Kotlin-2.1%20%7C%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin Jetpack Compose" />
    <img src="https://img.shields.io/badge/Engine-yt--dlp%20%2B%20FFmpeg-00F0FF?style=for-the-badge&labelColor=0E121A" alt="yt-dlp + FFmpeg" />
    <img src="https://img.shields.io/badge/UI-Night%20City%20%2F%20Corp%20Light-FCEE0A?style=for-the-badge&labelColor=07080D" alt="Dual Theme HUD" />
    <img src="https://img.shields.io/badge/CI-GitHub%20Actions-2088FF?style=for-the-badge&logo=githubactions&logoColor=white" alt="GitHub Actions" />
    <img src="https://img.shields.io/badge/License-MIT-22C55E?style=for-the-badge" alt="MIT License" />
  </p>
</div>

---

<div align="center">
  <img src="https://github.com/White-Wolf-dv/White-Wolf-dv/blob/main/Gif/101.gif" width="500" alt="Banner" />
</div>

## Overview

**edgerunners DL** is the native Android companion to **PulseFetch** (`youtube-DL-cyberpunk`). Instead of relying on a PC running a local Python server, it bundles **`yt-dlp` and `FFmpeg` directly inside the APK** via `io.github.junkfood02.youtubedl-android:0.18.1` — so everything runs cleanly on your smartphone with zero external services, no ads, and no telemetry.

Share any video, Short, or YouTube Music link directly from the YouTube app to inspect every available resolution, codec, HDR stream, subtitle track, and audio preset in a fast, high-contrast **Cyberpunk: Edgerunners** interface engineered with GPU-composited Jetpack Compose animations.

---

## Key Features

### Media Extraction & On-Device Engine
* **Full Video Quality Matrix:** Inspects and downloads up to `8K / 4K / 2K / 1080p60 / 720p / 480p / 360p / 240p / 144p` with codec chips (`AV1`, `VP9`, `H.264`, `HEVC`), `FPS` tags, `HDR` indicators, and estimated file sizes.
* **Smart Container Selection:**
  * **`MP4` (Compatible):** Prioritizes native `H.264 (avc1) + AAC (mp4a)` streams so downloaded files play cleanly across Android players, QuickTime, TVs, and Windows Media Player.
  * **`MKV` (Raw Mux):** Keeps original codecs (including `AV1 / VP9 / HDR`) without unnecessary re-encoding.
  * **`WEBM` (Native Web):** Merges YouTube's native `VP9 / AV1 + Opus` streams for optimal quality per megabyte.
* **Pro Audio Extraction:** Exports `MP3 (320 / 192 / 128 kbps)`, `M4A (AAC)`, `OPUS (160 kbps)`, `FLAC (Lossless)`, and `WAV (PCM)` with optional embedded cover art and metadata tags.
* **Subtitle Picker Sheet:** Custom accessible bottom sheet (`SubtitlePickerSheet`) listing manual and auto-generated subtitle tracks with Persian/English prioritization, muxed cleanly into `.srt` alongside video downloads.
* **Built-in `yt-dlp` Updater:** One-tap `UpdateChannel.STABLE` updater inside Settings (`CFG-01`) so extraction stays resilient as YouTube evolves.

### Android Integration & Background Stability
* **Direct Share Sheet Integration:** Registered for `ACTION_SEND` (`text/plain`) so sharing a link from **YouTube**, **Shorts**, **YouTube Music**, or **Chrome** launches straight into stream inspection.
* **Clipboard Quick-Paste:** One-tap paste button extracts and canonicalizes the first valid YouTube URL from arbitrary shared text.
* **Uninterrupted Foreground Downloads:** Runs active transfers inside `DownloadService` (`foregroundServiceType="dataSync"`) with throttled live progress notifications, speed/ETA readouts, lock-screen **Cancel**, and completion notifications.
* **Scoped Public Storage:** Stages downloads privately in cache, then exports cleanly via `MediaStore.Downloads` (Android 10+) or `FileProvider` + `MediaScannerConnection` (Android 7–9) into `Downloads/EdgerunnersDL/Video` and `Downloads/EdgerunnersDL/Audio` — immediately visible in Gallery and Music players.
* **Persistent Preferences:** Saves theme, FX state, cover-art embedding, and default video container asynchronously with **Jetpack DataStore Preferences**.

### Cyberpunk Tactical HUD & Motion
* **Authentic Dual Themes:** Switch live between **Night City** (void obsidian `#07080D`, hazard yellow `#FCEE0A`, Sandevistan cyan `#00F0FF`) and **Corp Light** (high-contrast daylight `#ECEEE6`, solid obsidian `#11141B` active bars with `#FCEE0A` ink, deep teal `#007387`).
* **45° Chamfered Geometry:** Custom Jetpack Compose `ChamferShape` polygons, repeating `-45°` hazard stripe, and full hairline borders across cards, buttons, pills, tabs, and progress bars.
* **60/120 FPS GPU-Only Animations:** Ambient drifting grid (auto-paused on `ON_STOP`), subtle CRT scanlines, diagonal **Sandevistan Sweep** overlay, chromatic **title glitch**, spring-pressed buttons, **20-segment VU Progress Meter**, and draining toast bar — all driven via `graphicsLayer` and `drawWithCache` to avoid per-frame recomposition.
* **Accessibility & Motion Discipline:** Zero emojis, zero external CDN font requests, `48dp` minimum touch targets, RTL layout with strict LTR isolation for technical tags/URLs, manual **`FX`** toggle, and automatic respect for `ANIMATOR_DURATION_SCALE`.

### Security & Scope
* **Strict Non-DRM Policy:** Explicitly rejects DRM-protected videos and streams (`drm: true` / `has_drm: true`).
* **YouTube Hostname Allowlist:** Accepts only validated single-video URLs from `youtube.com`, `www.youtube.com`, `m.youtube.com`, `music.youtube.com`, and `youtu.be` (`--no-playlist`).
* **Private by Default:** No browser cookie reading, no user accounts, no analytics, and no external telemetry.

---

<div align="center">

## Screenshots

| Night City Dark (`v1.0.0`) | Corp Light (`v1.0.0`) |
| :---: | :---: |
| <img src="doc/android-dark.png" alt="edgerunners DL Night City Dark" width="240" /> | <img src="doc/android-light.png" alt="edgerunners DL Corp Light" width="240" /> |

</div>

> *Note: Place your app screenshots in a `doc/` directory or update the image paths above before publishing.*

---

## Requirements & Installation

### Prerequisites
| Component | Requirement |
| :--- | :--- |
| **Android Phone** | Android 7.0 Nougat (`API 24`) or higher (targets `API 35`) |
| **Supported ABIs** | `arm64-v8a` and `armeabi-v7a` (single APK for 64-bit & 32-bit Android phones) |
| **Storage** | Free space matching downloaded media (temporary staging + final export) |
| **Local Build *(Optional)*** | JDK 17, Gradle `8.10.2`, Android SDK `Platform 35` & `Build Tools 35.0.0` |

### Installation
1. Download **`EdgerunnersDL-v1.0.0-Release-APK`** from your GitHub Actions run **Artifacts** (or GitHub Releases page).
2. Extract/open `app-release.apk` on your Android phone (works on both 64-bit `arm64-v8a` and 32-bit `armeabi-v7a` Android devices).
3. If an older build with a different signing key is installed, uninstall it first, then allow **Install unknown apps** if prompted.
4. Grant **Notifications** permission on Android 13+ so live background download progress appears in the shade. On Android 7–9, grant **Storage** permission so files can be written to `Downloads/`.
   * *On Android 10+, no broad storage permission is required thanks to `MediaStore` Scoped Storage.*

---

<div align="center">
  <img src="https://github.com/White-Wolf-dv/White-Wolf-dv/blob/main/Gif/136.gif" width="500" alt="Divider" />
</div>

## Quick Usage

### 1. Share Directly from YouTube
1. Open any video, Short, or track in **YouTube** / **YouTube Music**.
2. Tap **Share → edgerunners DL**.
3. The app validates the link, extracts all available qualities, and displays the hero preview card.

### 2. Paste Manually
1. Copy a YouTube URL to your clipboard.
2. Open **edgerunners DL** and tap the **Paste** icon (or **Paste & Scan** in the empty state).
3. You can also type/edit a link directly in the top URL bar and press **Search / Scan**.

### 3. Download Video or Audio
* **Tab `01` (Video):** Pick your container (`MP4` / `MKV` / `WEBM`), optionally select a subtitle track from **`SUB`**, and tap **Download** on your preferred quality tier.
* **Tab `02` (Audio):** Toggle cover art embedding on/off, then tap **Download** on `MP3 320/192/128`, `M4A`, `OPUS`, `FLAC`, or `WAV`.
* **Tab `03` (Queue):** Track live progress on the **20-segment VU Meter**, speed, and `ETA`. Use **Open** or **Share** when complete, **Cancel** mid-download, or **Retry** on failure.

---

## Configuration & Controls

| Setting | Default | Options / Behavior |
| :--- | :--- | :--- |
| **Theme Mode** | `Night City` | `Night City` (Dark) or `Corp Light` (High-Contrast Daylight) |
| **Sandevistan FX** | `On` | Toggles ambient grid drift, sweep, glitch, and spring effects |
| **Default Container** | `MP4` | `MP4` (`H.264/AAC` priority), `MKV` (raw), or `WEBM` |
| **Subtitle Track** | `Off` | Manual & auto-generated tracks converted to `.srt` |
| **Embed Cover Art** | `On` | Embeds thumbnail + metadata tags on supported audio formats |
| **yt-dlp Updater** | `Embedded` | Updates bundled `yt-dlp` binary via `UpdateChannel.STABLE` |
| **Output Location** | `Downloads/EdgerunnersDL` | Organized automatically into `Video/` and `Audio/` subfolders |

---

## Design Tokens

All colors, spacing, chamfer cuts, and motion timings are centralized in `ui/theme/Tokens.kt` with zero hardcoded `Color(0x...)` literals in screens or components.

| Semantic Token | Night City (Dark) | Corp Light | Role |
| :--- | :--- | :--- | :--- |
| `bg` | `#07080D` | `#ECEEE6` | Root canvas backdrop |
| `headerBg` | `#0A0C12` | `#11141B` | Tactical header & telemetry footer |
| `panel` / `panelElevated` | `#0E121A` / `#141A25` | `#F9FAF6` / `#FFFFFF` | Cards, tabs & input surfaces |
| `text` / `textStrong` | `#F3F6FB` / `#FFFFFF` | `#12161F` / `#06080C` | Body & headline typography |
| `muted` | `#98A6BB` | `#4B5568` | Captions, sizes & metadata |
| `hazard` / `onHazard` | `#FCEE0A` / `#07080D` | `#FCEE0A` / `#07080D` | Primary actions & `HDR` chips |
| `accent` | `#00F0FF` | `#007387` | Tactical highlights & VU meter |
| `success` | `#00FF9F` | `#007A4F` | Engine ready & completed jobs |
| `danger` | `#FF2A5F` | `#C4123E` | Errors, DRM refusal & destructive actions |

---

## Permissions

| Permission | Purpose | Scope |
| :--- | :--- | :--- |
| `INTERNET` | Stream inspection, media downloads & `yt-dlp` updates | All versions |
| `FOREGROUND_SERVICE` | Keep downloads running reliably in the background | All versions |
| `FOREGROUND_SERVICE_DATA_SYNC` | Declare data-sync foreground service type | Android 14+ |
| `POST_NOTIFICATIONS` | Show live progress and completion alerts | Android 13+ |
| `WRITE_EXTERNAL_STORAGE` | Export to public `Downloads/` folder | Android 7–9 only (`maxSdkVersion="28"`) |
| `READ_EXTERNAL_STORAGE` | Legacy file access | Android 7–9 only (`maxSdkVersion="28"`) |

---

## Project Structure

```text
edgerunners DL/
├── .github/workflows/
│   └── build-apk.yml                    # Automated Unit Test + Release APK CI/CD
├── build.gradle.kts                     # AGP 8.7.3, Kotlin 2.1.0, Compose Plugin
├── gradle.properties
├── settings.gradle.kts
└── app/
    ├── build.gradle.kts                 # R8 Minification, Legacy JNI Packaging, ABI Filter
    ├── proguard-rules.pro               # Keep rules for youtubedl-android / Jackson / JNI
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml      # Share intent, Foreground Service & FileProvider
        │   ├── res/                     # Adaptive Cyberpunk Vector Icon, Strings, File Paths
        │   └── java/com/edgerunners/dl/
        │       ├── EdgerunnersApp.kt    # Dependency container
        │       ├── MainActivity.kt      # Edge-to-edge host, Share intent & Permissions
        │       ├── domain/
        │       │   └── Models.kt        # Immutable state, presets & typed error hierarchy
        │       ├── data/
        │       │   ├── UrlValidator.kt  # Strict YouTube host allowlist & canonicalizer
        │       │   ├── FormatParser.kt  # JSON format parser, DRM guard & tier grouping
        │       │   ├── YtDlpEngine.kt   # On-device yt-dlp + FFmpeg wrapper & updater
        │       │   ├── MediaExporter.kt # Scoped Storage MediaStore + FileProvider exporter
        │       │   ├── QueueRepository.kt
        │       │   └── SettingsStore.kt # Jetpack DataStore persistence
        │       ├── service/
        │       │   └── DownloadService.kt # Foreground download queue + notifications
        │       └── ui/
        │           ├── MainViewModel.kt # StateFlow + UDF state coordinator
        │           ├── theme/
        │           │   ├── Tokens.kt    # 3-tier Night City & Corp Light tokens
        │           │   ├── ChamferShape.kt
        │           │   └── Theme.kt     # Material 3 bridge + reduced-motion detection
        │           ├── components/
        │           │   ├── HudAmbient.kt      # Grid drift, hazard stripe, sweep & glitch
        │           │   └── CyberComponents.kt # Buttons, chips, VU meter, toast & sub sheet
        │           └── screens/
        │               └── MainScreen.kt      # Header, URL bar, tabs 01/02/03 & queue UI
        └── test/
            └── java/com/edgerunners/dl/data/
                ├── UrlValidatorTest.kt
                └── FormatParserTest.kt
```

---

## Building from Source

### 1. Automated CI/CD (GitHub Actions)
Push this repository to `main` or `master` (or run **Build Android APK** manually via `workflow_dispatch`). The workflow automatically:
1. Detects `settings.gradle.kts` and installs `platforms;android-35` + `build-tools;35.0.0` via the runner's pre-installed `sdkmanager`.
2. Sets up **JDK 17 (Temurin)** and **Gradle 8.10.2**.
3. Runs JVM unit tests (`gradle testDebugUnitTest --no-daemon`).
4. Builds a single R8-minified release APK (`gradle assembleRelease --no-daemon`) for `arm64-v8a` and `armeabi-v7a`, signed with `v1 + v2 + v3`.
5. Verifies the APK signature with `apksigner verify --verbose` and uploads **`EdgerunnersDL-v1.0.0-Release-APK`** (`30`-day retention).

> *Note: To keep the exact same signing key across CI builds (preventing update signature mismatch errors), configure `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` in GitHub Secrets. When unset, CI falls back to the debug keystore with `v1 + v2 + v3` enabled.*

### 2. Local Build
Open the project in Android Studio (JDK 17) or run:
```bash
gradle testDebugUnitTest assembleRelease --no-daemon
```

---

## Troubleshooting

| Issue | Cause & Solution |
| :--- | :--- |
| **"Sign in to confirm" / extraction error** | YouTube occasionally updates its player scripts. Open **Settings (`CFG-01`) → Update yt-dlp** and re-scan the link. |
| **Only 720p or M4A available (`PROG-ONLY`)** | The bundled `FFmpeg` module failed to initialize on your device ABI. Verify your APK includes your phone's architecture (`arm64-v8a` or `armeabi-v7a`) and reinstall. |
| **Video refused with DRM error** | By design, DRM-protected content (movies, paid rentals, Widevine streams) is strictly blocked and cannot be downloaded. |
| **Downloads stop in the background** | Battery optimization on some OEM ROMs (MIUI, One UI, ColorOS) may kill foreground services. Set **edgerunners DL** battery mode to **Unrestricted**. |
| **No notification progress shown** | Enable **Notifications** for **edgerunners DL** in Android **App Info → Notifications** (required on Android 13+). |

---

## Disclaimer

This tool is intended solely for personal, offline viewing of public non-DRM content (such as educational videos, Creative Commons media, or your own uploads). It does not bypass DRM, paywalls, or access controls. Please respect creators' rights and platform terms of service.

---

## 📄 License

This project is licensed under the **MIT License**.

- Free for personal, open-source, and modification use in accordance with MIT terms.
- Proper attribution to the original author should be preserved.

**Original Author:** White-Wolf-dv

© 2026 White-Wolf-dv. All rights reserved.
