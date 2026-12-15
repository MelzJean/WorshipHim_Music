# WorshipHim Music — Architecture

## Overview

WorshipHim Music is a pure-Kotlin Android application built with Jetpack Compose, Material 3, and AndroidX Media3. The codebase follows a **feature-first MVVM + Unidirectional Data Flow (UDF)** architecture with manual dependency injection via `AppContainer`.

## Architectural Principles

1. **Feature-First Modularity**: Code is organized by domain capability and feature boundaries under `com.casipong.worshiphim.music`.
2. **Unidirectional Data Flow (UDF)**:
   - UI screens observe immutable `StateFlow<UiState>` exposed by their ViewModel.
   - User interactions dispatch typed events/intents to the ViewModel.
   - ViewModels coordinate domain/repository calls and emit updated UI state.
3. **Manual Dependency Injection (`AppContainer`)**:
   - An application-scoped `AppContainer` constructs and wires singletons (Ktor `HttpClient`, Room `Database`, `MediaController`/Media3 session bindings, and repositories) without code-generation DI frameworks.
   - ViewModels receive only the repositories or use-case dependencies they need via simple factory helpers.
4. **Pure Kotlin Domain Layer**:
   - `core/domain` contains pure Kotlin models, enums, and business rules with zero Android framework imports.
5. **Asynchronous Execution**:
   - Audio playback, Media3 session updates, Room database queries, and Ktor network requests run on background coroutines (`Dispatchers.IO` / `Dispatchers.Default`) and expose reactive `Flow` streams.

## Package Structure

```text
com.casipong.worshiphim.music
├── core
│   ├── audio          # Media3 ExoPlayer, MediaSessionService, and playback controller
│   ├── data           # Room database, DAOs, MediaStore local scanner, and repositories
│   ├── datastore      # DataStore Preferences reactive SettingsRepository
│   ├── domain         # Pure Kotlin domain models (WorshipTrack, HomeGenre, PlaybackState)
│   ├── network        # Unauthenticated Ktor data sources (RadioBrowser, Jamendo)
│   └── ui
│       ├── theme      # Liquid Glass Light & Dark Material 3 theme, colors, typography, modifiers
│       └── components # Shared Liquid Glass UI components and dialogs
├── feature
│   ├── home           # Home discovery feed, worship spotlights, and Gospel/CCM genre pills
│   ├── explore        # Gospel & CCM discovery, 24/7 live radio, and genre browsing
│   ├── player         # Mini-player capsule, full-screen Liquid Glass player, and queue controls
│   ├── library        # Saved tracks, offline Room-cached worship music, and playlists
│   └── settings       # Appearance, network-aware streaming quality, SAF download folder, DSP
├── AppContainer.kt    # Manual dependency injection container
├── WorshipHimApplication.kt
└── MainActivity.kt    # Single-activity Compose host and edge-to-edge navigation shell
```

## Technology Stack

- **UI**: Jetpack Compose + Material 3 + Navigation Compose (no XML layouts, no Fragments)
- **Audio**: AndroidX Media3 (`media3-exoplayer`, `media3-session`, `media3-ui-compose`)
- **Concurrency**: Kotlinx Coroutines & Flow
- **Networking**: Ktor Client (Android engine + ContentNegotiation + Kotlinx Serialization JSON)
- **Settings**: Jetpack DataStore Preferences (`datastore-preferences`)
- **Local Persistence**: Room (with KSP) for offline tracks, favorites, and playlists
- **Image Loading**: Coil Compose for album artwork
