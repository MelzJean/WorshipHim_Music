# WorshipHim Music

A pure-Kotlin Android Gospel and Contemporary Christian Music (CCM) streaming and offline worship player built with Jetpack Compose, Material 3 Liquid Glass, and AndroidX Media3—with zero third-party login required.

## Downloads

Download the latest **Release** or **Debug** APK directly from the [GitHub Releases](https://github.com/casipong/WorshipHim_Music/releases) page.

## Features

- **No-Login Gospel & CCM Streaming**: Live 24/7 Christian radio via RadioBrowser, full-length Jamendo CCM/Gospel tracks, and local device `MediaStore` audio scanning.
- **Spatial Liquid Glass UI**: Dual-theme Material 3 interface supporting **Dark Obsidian** (`#0B0D12` with `#CABEFF` violet-lavender and `#FABC45` warm gold) and **Light Alabaster** (`#F7F8FA` translucent glass surfaces with `#4F46E5` indigo and `#B45309` amber).
- **Rich Audio & Storage Settings**: Reactive DataStore Preferences for theme mode, glass refraction, network-aware Wi-Fi/Mobile streaming quality, custom Storage Access Framework download folder, crossfade, gapless playback, and sleep timer.
- **Background Media3 Playback**: Lock-screen media controls, gapless transitions, crossfade, loudness normalization, and Room offline library persistence.

## Tech Stack

- **Language**: 100% Pure Kotlin (no C++/NDK)
- **UI**: Jetpack Compose + Material 3 + Navigation Compose
- **Audio & Media**: AndroidX Media3 (`media3-exoplayer`, `media3-session`, `media3-ui-compose`)
- **Settings**: Jetpack DataStore Preferences (`datastore-preferences`)
- **Local Database**: Room (`room-runtime`, `room-ktx`, `room-compiler` via KSP)
- **Networking & Serialization**: Ktor Client (`ktor-client-android`, `ktor-client-content-negotiation`, `ktor-serialization-kotlinx-json`)
- **Concurrency**: Kotlinx Coroutines & Flow
- **Image Loading**: Coil (`coil-compose`)

## Package Separation (Side-by-Side Installs)

Debug and Release builds use distinct application IDs and launcher names so both can be installed simultaneously on the same device:

| Variant | Application ID | App Name | Version Suffix |
| :--- | :--- | :--- | :--- |
| **Release** | `com.casipong.worshiphim.music` | `WorshipHim Music` | `1.0.0` |
| **Debug** | `com.casipong.worshiphim.music.debug` | `WorshipHim Music Debug` | `1.0.0-debug` |

## Documentation

- [ARCHITECTURE.md](ARCHITECTURE.md) — Feature-first MVVM + UDF architecture, `AppContainer` DI, and package layout
- [DESIGN.md](DESIGN.md) — Dual-theme Liquid Glass design tokens and typography
- [RELEASENOTES.md](RELEASENOTES.md) — User-facing release notes published with each GitHub Release
- [AGENTS.md](AGENTS.md) — Engineering standards and code quality rules
