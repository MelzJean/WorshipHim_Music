# AGENTS.md — Engineering Rules for AI Coding Agents

All AI coding agents working in this repository must follow these rules without exception:

## 1. File Size & Modularity
- **Keep every Kotlin file strictly within 200–250 lines of code max.**
- Before a composable, ViewModel, repository, or utility file exceeds 250 lines (aiming to keep files around 200–250 lines at most), split it into focused, single-responsibility files within the appropriate `core/` or `feature/` package.

## 2. Kotlin, Native Audio DSP & Modern Android UI
- **Never introduce XML layouts or Fragments.**
- **Native C++ / NDK / JNI is permitted only for low-latency audio DSP** (such as KissFFT STFT/iSTFT and ONNX Minus-One processing); keep all app logic in Kotlin.
- Build all UI exclusively with **Jetpack Compose** and **Material 3** using the Liquid Glass theme tokens in `core/ui/theme`.
- Keep `core/domain` free of Android framework dependencies.

## 3. App Identity & Build Variants
- **Preserve separate `.debug` and release package IDs**:
  - Release `applicationId`: `com.casipong.worshiphim.music`
  - Debug `applicationIdSuffix`: `.debug` (resulting in `com.casipong.worshiphim.music.debug`) and `versionNameSuffix = "-debug"`.
- **Keep `WorshipHim Music` properly spaced** in `app/src/main/res/values/strings.xml` (`WorshipHim Music`) and `app/src/debug/res/values/strings.xml` (`WorshipHim Music Debug`).

## 4. Release & Changelog Discipline
- **Always update `RELEASENOTES.md`** before bumping `versionCode`/`versionName` in `app/build.gradle.kts` or creating a git release tag (`v*`).
- Keep `RELEASENOTES.md` clean, user-facing, and free of stray markdown artifacts or internal developer chatter, as CI publishes it directly as the GitHub Release body.

## 5. Performance, Null Safety & Bug Prevention
- **Optimize for smooth UX**: Minimize unnecessary recompositions (use `remember`, `@Immutable`/`@Stable` state models, stable keys in lazy lists, and background dispatchers for I/O and audio work).
- **Inspect for nullability & bugs**: Avoid unsafe `!!` operators, guard nullable/blank inputs explicitly, and handle edge cases (empty states, missing network, lifecycle/playback interruptions) cleanly.

## 6. Search Filtering Separation
- **Search Filtering Separation**: User-initiated `SearchScreen` queries MUST use `WorshipSearchFilter.isAllowedInUserSearch` (never `isAllowedInAutoDiscovery` or `isStrictTagalogWorship`). `isAllowedInUserSearch` must never allow unverified secular artists like `"air supply"`, while always allowing tracks whose artist/channel is a verified worship ministry (so `"kanlungan mj flores"` passes) or whose title/artist contains English/Tagalog/Bisaya worship markers.

## 7. Build Verification
- **DO NOT RUN `assembleDebug` OR `compileDebugKotlin` MOVING FORWARD. THE USER WILL RUN BUILDS MANUALLY.**
