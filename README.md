<div align="center">

# CAROO

**Native Android 3D vehicle customizer with an offline-first Material 3 Expressive dark UI.**

[![Latest Release](https://img.shields.io/badge/release-v0.14-D4E4F7?style=flat-square&labelColor=181B21)](https://github.com/aafthxb/caroo/releases/latest)
[![Platform](https://img.shields.io/badge/platform-Android%2010%2B-9AA0A8?style=flat-square&labelColor=181B21&logo=android&logoColor=D4E4F7)](#tech-stack)
[![Language](https://img.shields.io/badge/kotlin-2.1.0-9AA0A8?style=flat-square&labelColor=181B21&logo=kotlin&logoColor=D4E4F7)](#tech-stack)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-9AA0A8?style=flat-square&labelColor=181B21&logo=jetpackcompose&logoColor=D4E4F7)](#tech-stack)
[![Build](https://github.com/aafthxb/caroo/actions/workflows/android-release.yml/badge.svg)](https://github.com/aafthxb/caroo/actions/workflows/android-release.yml)

[Download Latest APK (`v0.14`)](https://github.com/aafthxb/caroo/releases/latest) · [Architecture](#architecture--monorepo-structure) · [Getting Started](#getting-started-local-build) · [Roadmap](#roadmap)

</div>

---

## Overview & Key Features (`v0.14`)

CAROO is a native Kotlin & Jetpack Compose Android application (`com.caroo.vehiclestudio`, `minSdk 29`, `targetSdk 35`) built around a dark studio interface for browsing vehicles, staging walk-around captures, and previewing customization states completely offline.

> **Current Status (`v0.14`):** The 3D Studio currently runs in an **offline-first placeholder phase** using staged drawable renders (`StudioAssetSource.ReferenceImagePreview`). Real-time `.glb` rendering via SceneView / Filament, WebView bridges, and server-side 360° reconstruction are **planned** and tracked in the [Roadmap](#roadmap).

### What's Shipped in `v0.14`

- **Material 3 Expressive Dark UI**
  - Layered slate-charcoal surface hierarchy (`#0F1115`, `#181B21`, `#21252D`) with brushed titanium accents (`#D4E4F7`) and zero wireframe card borders.
  - Stacked 4-tab `NavigationBar` for core destinations.
  - Bundled **Manrope** typography (`regular`, `medium`, `semibold`, `bold`) with tabular numerals (`tnum`) for crisp telemetry and spec alignment.
- **Fluid Motion & Transitions**
  - `SharedTransitionLayout` element transitions across catalog and studio views.
  - Spring-based motion tokens (`ui/theme/Motion.kt`) and predictive-back support (`android:enableOnBackInvokedCallback="true"`).
- **Offline-First 3D Studio (Placeholder Phase)**
  - Launches instantly with zero network, server, or WebView dependency via `StudioAssetSource.ReferenceImagePreview` and `OfflineReferenceStudioAssetRepository`.
  - Interactive camera presets, paint / finish / wheel / caliper state previewing, and Undo/Redo history stack (`VehicleRenderState`).
  - Cleanly isolated `StudioAssetSource.RemoteGlbModel` + `RemoteGlbCacheSeam` interfaces ready for a future SceneView / Filament `.glb` renderer.
- **6 Core Screens**
  1. **Home Showroom** — Featured vehicles and quick-entry studio launch.
  2. **Explore Catalog** — Filterable stock vehicle catalog.
  3. **360° Scan HUD** — Guided CameraX capture interface.
  4. **Garage** — Saved builds and local scan placeholders.
  5. **Account & Settings** — Profile and preferences with Developer Options collapsed by default.
  6. **In-App GitHub Release Updater (`UpdateGateScreen`)** — Checks `aafthxb/caroo` releases, downloads the signed APK with OkHttp, and hands off installation via `FileProvider`.

---

## Architecture & Monorepo Structure

```text
Caroo/
├── .github/workflows/
│   └── android-release.yml      # Tag-triggered (v*) signed APK release pipeline
├── android/                     # Native Kotlin + Jetpack Compose Android app (v0.14)
│   ├── app/src/main/
│   │   ├── java/com/caroo/vehiclestudio/
│   │   │   ├── data/            # model/, repository/, studio/, updater/
│   │   │   └── ui/              # components/, navigation/, screens/, theme/
│   │   └── res/font/            # Bundled Manrope TTFs (regular, medium, semibold, bold)
│   ├── app/src/test/            # JUnit 4 unit tests (Studio3DOfflineTest, UpdateModalStateMachineTest)
│   └── gradle/libs.versions.toml
├── docs/
│   ├── BRIDGE_CONTRACT.md       # Spec for future native/3D bridge integration
│   ├── DESIGN_SYSTEM.md         # Studio HUD design tokens & layout guidance
│   ├── PRD_v0.2.pdf             # Product requirements document
│   └── references/              # Raw HTML/PNG design source of truth (excluded from APK)
├── shared/mocks/                # Shared JSON mock datasets (stock, parts, garage)
└── web/                         # Next.js web prototype / companion directory
```

> **Note:** `docs/references/` intentionally lives outside `android/app/` so raw design exports and reference screenshots never bloat the compiled APK.

---

## Tech Stack

| Layer | Technology | Notes |
| --- | --- | --- |
| **Language** | Kotlin `2.1.0` | JVM target `17`, `kotlinx.serialization` `1.7.3`, Coroutines `1.9.0` |
| **UI Framework** | Jetpack Compose | BOM `2024.12.01`, Navigation Compose `2.8.5` |
| **Design System** | Material 3 Expressive | Custom dark palette (`#0F1115` / `#181B21` / `#21252D`, accent `#D4E4F7`) |
| **Typography** | Manrope (bundled TTFs) | 4 weights in `res/font/` with tabular numerals (`tnum`) |
| **Media & Camera** | Coil `2.7.0` · CameraX `1.4.1` | Image loading and guided 360° capture HUD |
| **Networking** | OkHttp `4.12.0` | GitHub Releases updater check & APK download (`FileProvider`) |
| **Testing** | JUnit `4.13.2` | Offline 3D state & update modal state-machine unit tests |
| **CI / Release** | GitHub Actions | Temurin JDK 17 + Gradle `8.11.1` signed APK release on `v*` tags |
| **3D Engine *(Planned)*** | SceneView / Filament | Real-time `.glb` PBR pipeline behind `StudioAssetSource.RemoteGlbModel` |

---

## Screenshots / Previews

<!--
  Drop PNG/WebP screenshots into `docs/screenshots/` and replace each placeholder cell below, e.g.:
  <img src="docs/screenshots/home.png" alt="Home Showroom" width="180" />
-->

| Home | Explore | 3D Studio | Scan | Update Modal |
| :---: | :---: | :---: | :---: | :---: |
| *Coming soon* | *Coming soon* | *Coming soon* | *Coming soon* | *Coming soon* |

---

## Getting Started (Local Build)

### Prerequisites

- **JDK 17** (Eclipse Temurin 17 recommended)
- **Android Studio** (with Android SDK API `35` installed; `minSdk 29`)
- **Gradle `8.11.1`** *(used by CI; `android/gradle/wrapper/gradle-wrapper.properties` targets `8.9` — install Gradle or open `android/` in Android Studio)*

### Clone, Build & Test

```bash
git clone https://github.com/aafthxb/caroo.git
cd caroo/android

# Build the debug APK
gradle :app:assembleDebug

# Run unit tests (Studio3DOfflineTest, UpdateModalStateMachineTest)
gradle :app:testDebugUnitTest
```

### Release Signing

Signed release APKs (`Caroo-<tag>.apk`) are built and published automatically by [`.github/workflows/android-release.yml`](.github/workflows/android-release.yml) when a `v*` tag is pushed (or via manual `workflow_dispatch`). Signing credentials are injected exclusively from GitHub Actions Secrets:

- `CAROO_KEYSTORE_BASE64`
- `CAROO_STORE_PASSWORD`
- `CAROO_KEY_ALIAS`
- `CAROO_KEY_PASSWORD`

For local release builds, keep your own `keystore.properties` untracked inside `android/`.

---

## Roadmap

### Current (`v0.14`)
- Offline-first native Compose showroom, explore catalog, scan HUD, garage, settings, and in-app GitHub release updater.
- Staged studio preview (`StudioAssetSource.ReferenceImagePreview`) with paint, finish, wheel, and caliper state plus Undo/Redo history.

### Next (Planned)
- **Real-time `.glb` PBR rendering** via SceneView / Filament wired behind the existing `StudioAssetSource.RemoteGlbModel` seam.
- **Material-slot contract** standardizing `paint_body`, `rims`, `calipers`, and `glass` overrides for live shader updates.
- **360° walk-around video-to-3D backend pipeline** with async job status and SHA-256-verified local `.glb` caching (`RemoteGlbCacheSeam`).

---

## Author & License

Created and maintained by [**@aafthxb**](https://github.com/aafthxb).

No license file is currently included in this repository — all rights reserved until a license is added.
