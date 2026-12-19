# Dark Studio HUD — Design System

This document is the single source of truth for UI/UX styling across the **Native Android Shell (Jetpack Compose)** and **Embedded Web 3D Customizer (Next.js + Tailwind CSS)**. Both surfaces must share identical color tokens, typography, corner radii, and spacing so the native-to-WebView handoff is visually seamless.

---

## 1. Color Tokens (1:1 Parity)

Strictly dark-mode only so vehicle paint reflections, metallic clearcoats, and HDRI studio lighting remain the visual focal point. Disable Android Dynamic Color (Material You) completely.

| Token Name | Hex / Value | Compose (`Color.kt`) | Tailwind (`globals.css`) | Usage |
| :--- | :--- | :--- | :--- | :--- |
| **Canvas Background** | `#0B0D10` | `CanvasBg` | `--bg-canvas` | App backdrop, WebView background, skeleton mask |
| **Surface / Card** | `#14171D` | `SurfaceCard` | `--bg-surface` | Catalog cards, garage items, bottom sheets |
| **Elevated Glass** | `rgba(20, 23, 29, 0.78)` | `SurfaceGlass` | `--bg-glass` | Floating 3D HUD toolbars & CameraX overlays (`12px` blur) |
| **Border / Hairline** | `#232833` | `BorderSubtle` | `--border-subtle` | 1px card outlines, dividers, input borders |
| **Primary Accent** | `#3B82F6` | `AccentPrimary` | `--accent-primary` | Primary CTAs, active tabs, selected zone ring |
| **Secondary Accent (Alt)** | `#E11D48` | `AccentTrack` | `--accent-track` | Sport/Track badges or optional destructive/recording states |
| **Status: Ready / Good** | `#10B981` | `StatusReady` | `--status-ready` | Completed `.glb` scans, passed capture checks |
| **Status: Processing / Fair** | `#F59E0B` | `StatusWarn` | `--status-warn` | Active reconstruction queue, Tier 3 partial scan badge |
| **Status: Error / Poor** | `#EF4444` | `StatusError` | `--status-error` | Glare/blur capture alerts, Tier 4 failed scan |
| **Text Primary** | `#F8FAFC` | `TextPrimary` | `--text-primary` | Headings, vehicle titles, primary labels |
| **Text Muted** | `#94A3B8` | `TextMuted` | `--text-muted` | Body styles, specs, timestamps, helper copy |

---

## 2. Typography

| Role | Font Family | Weight | Tracking / Notes |
| :--- | :--- | :--- | :--- |
| **Display & Headings** | `Space Grotesk` (or `Plus Jakarta Sans`) | `600`–`700` | `-0.02em` tight tracking for vehicle names & section titles |
| **UI Body & Labels** | `Inter` | `400`–`500` | Clean legibility for buttons, chips, and sheet copy |
| **Telemetry & Specs** | `JetBrains Mono` | `500` | Uppercase tags (`WAGON_R`, `#1E3A8A`, `45s`, `96% MATCH`, `v1.2.0`) |

---

## 3. Geometry, Spacing & Elevation

- **Card & Sheet Radius:** `16px` (`16.dp`)
- **Buttons & Inputs:** `12px` (`12.dp`)
- **Chips & Filter Pills:** `999px` (`CircleShape`)
- **Base Spacing Grid:** `4px` (`4.dp`) increments; standard screen horizontal padding is `16px` (`16.dp`).
- **3D Viewport Rule:** Bottom dock controls must never occlude more than **38%** of the viewport height in their default active state.

---

## 4. Approved Component Stack

### Web 3D Customizer (`web/`)
- **Primitives:** `shadcn/ui` (Radix UI) themed with Dark Studio tokens
- **Bottom Dock:** `Vaul` mobile drawer with 3 snap points (`0.20` peek, `0.38` active, `0.75` expanded)
- **Motion:** `Framer Motion` (`layoutId` sliding pills for tabs & spring transitions)
- **Icons:** `Lucide React` (`1.5px` stroke)
- **Toasts:** `Sonner` (dark glass toast for AI Styling confirmations & save states)

### Native Android Shell (`android/`)
- **Primitives:** Jetpack Compose + Material 3 with a fully custom dark `ColorScheme`
- **Sheets:** Material 3 `BottomSheetScaffold` (`16.dp` top corners + subtle drag handle)
- **Media:** `Coil` for cached WebP garage thumbnails with dark `#14171D` shimmer
- **Blur / Glass:** `Haze` library (Android 12+ `RenderEffect` blur with `0.88f` translucent `#14171D` fallback on Android 10–11)
- **Icons:** Lucide / Material Symbols Rounded (`1.5.dp` weight)

---

## 5. Screen-by-Screen UI Contracts

### 5.1 Mandatory In-App GitHub Auto-Updater Gate (Android)
- Runs on app launch before entering Auth/Home.
- If a newer stable GitHub Release exists, locks the user on a full-screen `#0B0D10` gate (non-dismissible, back button disabled).
- Shows current vs. latest version in `JetBrains Mono`, release notes summary, primary `"Download & Update"` CTA, live in-app download progress bar (`MB / MB` + `%`), and triggers Android `FileProvider` APK install intent upon completion.

### 5.2 Navigation Shell (Android)
- Flat 3-slot bottom bar: **Showroom** (Left) | **Scan 360°** (Elevated Center FAB) | **My Garage** (Right).
- Top-right circular avatar opens **Profile & Settings**.

### 5.3 Showroom — Stock 3D Catalog (Android)
- Top segmented toggle: **Cars** | **Bikes**.
- Horizontally scrollable body-style filter chips (`All`, `Hatchback`, `Sedan`, `SUV`, `Coupe` / `Street`, `Sport`, `Cruiser`).
- Dark studio vehicle cards (`#14171D`, `1px` `#232833` border) with vehicle title, monospace body-style badge, and `Multi-Zone 3D` pill.

### 5.4 Guided 360° Capture HUD & AI Pre-Scan Review (Android)
- Edge-to-edge CameraX viewfinder with top floating `Car | Bike` toggle and `Gallery Upload` button.
- Translucent center silhouette outline + single-line guidance banner + bottom shutter button with 45–60s radial progress ring.
- Post-capture **AI Pre-Scan Review Sheet**: horizontal strip of 4–6 keyframes, 4 traffic-light quality chips (`Lighting`, `Framing`, `Stability`, `Background`), detected vehicle card with confidence badge and one-tap **Edit / Override** dropdowns, and `"Start 3D Reconstruction"` CTA.

### 5.5 My Garage (Android)
- Segmented control: **Saved Builds** | **My Scans**.
- Active scans show a shimmer progress card (`Checking` -> `Reconstructing` -> `Ready`).
- Honest scan tier badges (`Clean Scan` emerald, `Partial Scan` amber, `Failed` crimson with `"Customize Matching Stock Model"` fallback button).

### 5.6 Embedded 3D Customizer (WebView)
- **Top Floating HUD:** Back button, vehicle name + mode badge (`Multi-Zone` vs. `Scan Tint`), Camera Reset, AI Style Sparkle, Export, and primary `Save` pill.
- **Bottom Dock Tabs:** `Paint` | `Parts` | `Kits` | `AI Style`.
- **Adaptive Stock vs. Scan Rules:**
  - **Stock Models:** Show multi-zone paint pills (`Body`, `Roof`, `Hood`, `Rims`, `Calipers` / `Tank`, `Fairing`, `Fenders`) and all 4 finishes (`Gloss`, `Matte`, `Metallic`, `Carbon`).
  - **Scanned Models:** Hide zone pills (show `Unified Body Tint`), hide `Carbon` finish, and reveal a collapsible `"Fine-Tune Position"` panel (`X / Y / Z / Scale` micro-sliders) inside the `Parts` tab.
