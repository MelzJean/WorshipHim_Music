# WorshipHim Music

A global, multilingual gospel and worship music streaming player for Android—connecting believers across 40+ languages with a calm, distraction-free listening experience.

## Downloads

Download the latest **Release** or **Debug** APK directly from the [GitHub Releases](https://github.com/<your-username>/WorshipHim_Music/releases) page.

## Features

- **Global Multilingual Discovery**: Filter and explore gospel and worship music across 40+ languages and traditions.
- **Background Audio Playback**: Reliable background streaming and lock-screen/notification media controls powered by AndroidX Media3.
- **Liquid Glass UI**: Dual-theme Material 3 interface supporting **Dark Mode** (Obsidian `#0B0D12` with warm gold and luminous violet accents) and **Light Mode** (`#F7F8FA` alabaster glass surfaces).
- **Offline Caching**: Local Room persistence for saved tracks and language metadata.

## Tech Stack

- **Language**: 100% Pure Kotlin (no C++/NDK)
- **UI**: Jetpack Compose + Material 3 (Liquid Glass design system)
- **Audio & Media**: AndroidX Media3 (`media3-exoplayer`, `media3-session`, `media3-ui-compose`)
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
- [RELEASENOTES.md](RELEASENOTES.md) — User-facing release notes published with each GitHub Release
- [AGENTS.md](AGENTS.md) — Engineering standards and code quality rules
