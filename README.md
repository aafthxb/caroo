# 360° Vehicle Scan & Interactive 3D Customization Platform

A hybrid **Android (Kotlin / Jetpack Compose)** + **Web 3D (Next.js / React Three Fiber)** platform that lets car and motorcycle owners either pick from a categorized Stock 3D Catalog or capture a guided 360° walk-around video of their own vehicle for cloud 3D reconstruction and real-time customization.

---

## Monorepo Structure

```text
vehicle-3d-platform/
├── docs/
│   ├── PRD_v0.2.pdf            # Master Product Requirements Document
│   ├── DESIGN_SYSTEM.md        # Dark Studio HUD tokens & component stack
│   └── BRIDGE_CONTRACT.md      # Android <-> WebView JS interface spec
├── shared/
│   └── mocks/                  # Phase 1 shared JSON datasets (stock, parts, garage)
├── web/                        # Next.js + Tailwind + shadcn/ui + Vaul + R3F Customizer
└── android/                    # Native Jetpack Compose shell + CameraX + GitHub Auto-Updater
```

---

## Build Plan

### Phase 1 — Complete UI/UX + Mandatory In-App GitHub Auto-Updater (Current)
1. **Mandatory In-App GitHub APK Auto-Updater (`android/.../updater/`):** Checks GitHub Releases API on launch; blocks outdated builds with a full-screen `#0B0D10` gate, downloads the stable APK with live progress, and triggers the Android installer via `FileProvider`.
2. **Native Android Shell UI (`android/`):** Dark Studio HUD screens for Login, Showroom (Stock Catalog), My Garage (`Saved Builds` + `My Scans`), Guided 360° CameraX HUD, AI Pre-Scan Review Sheet, and the `#0B0D10` WebView skeleton mask.
3. **Web 3D Customizer UI (`web/`):** Mobile-first (`390x844`) Dark Studio HUD with placeholder 3D stage, transparent top HUD, Vaul collapsible bottom dock (`Paint`, `Parts`, `Kits`, `AI Style` with Stock vs. Scan adaptive states), and Build Export modal.

### Phase 2 — Core Functionality Wiring
1. Swap placeholder 3D stage for React Three Fiber + Drei HDRI studio showroom & `.glb` loader.
2. Connect Supabase Auth, PostgreSQL schema, and Storage buckets.
3. Wire KIRI Engine (or equivalent) video-to-3D reconstruction API + async job polling.
4. Connect Capture Quality / Vehicle Recognition Agent and AI Styling Agent.

---

## Quickstart (Once Scaffolded)

### Web Customizer (`web/`)
```bash
cd web
npm install
npm run dev
# Preview mobile-first at http://localhost:3000/customizer/stock_hatch_wagonr (390x844 viewport)
```

### Android Shell (`android/`)
1. Open `android/` in Android Studio.
2. Set your GitHub repository (`OWNER/REPO`) in `GitHubReleaseChecker.kt` for the auto-updater.
3. Run on an Android 10+ physical device or emulator.
