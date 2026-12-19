# Android <-> WebView JS Bridge Contract

This document defines the exact communication protocol between the **Native Android Shell (Kotlin / Jetpack Compose)** and the **Embedded 3D Customizer (Next.js + React Three Fiber)**.

---

## 1. Initialization Payload (Android -> WebView)

Before loading the customizer URL (or immediately via `evaluateJavascript` on `onPageStarted`), Android injects a read-only bootstrap object onto `window`:

```typescript
interface VehicleStudioInitPayload {
  authToken: string;           // Active Supabase JWT (zero double-login)
  userId: string;
  vehicleId: string;           // Stock catalog ID or user vehicle ID
  buildId?: string | null;     // Optional saved build ID to hydrate
  sourceType: "stock" | "scan";
  safeAreaTop: number;         // Status bar inset in CSS px
  safeAreaBottom: number;      // Gesture / nav bar inset in CSS px
  appVersion: string;          // e.g. "0.1.0"
}
```

Android injects this as:
```javascript
window.__VEHICLE_STUDIO_INIT__ = { ...payload };
```
The WebView reads `window.__VEHICLE_STUDIO_INIT__` on mount and applies `--safe-area-top` and `--safe-area-bottom` CSS variables so floating HUD controls never collide with camera cutouts or gesture bars.

---

## 2. WebView -> Android (`window.AndroidBridge`)

Registered in Kotlin via `webView.addJavascriptInterface(WebAppInterface(...), "AndroidBridge")`.

| Method Signature | Trigger | Native Android Behavior |
| :--- | :--- | :--- |
| `onViewerReady()` | Fired once the 3D scene (or Phase 1 stage) and initial UI are painted | Cross-fades out the `#0B0D10` native skeleton overlay over `200ms` (eliminating white flashes). |
| `onDirtyStateChange(isDirty: boolean)` | Fired whenever paint, parts, or kits differ from the last saved state | Tracks whether hardware back-press should show an `"Unsaved changes"` confirmation dialog. |
| `onBackHandled(handled: boolean)` | Fired in response to `window.VehicleStudioBridge.handleNativeBackPress()` | If `false` (web is at root state), Android either shows unsaved-changes prompt or navigates back to Garage. |
| `onBuildSaved(buildJson: string)` | Fired after a user saves a customized build | Updates local Garage cache/state and triggers a subtle haptic/toast confirmation. |
| `onRequestExport(type: string, dataUrlOrJson: string)` | Fired from Export modal (`"png"` or `"json"`) | Saves PNG to Pictures / downloads JSON and opens the Android Share Sheet. |
| `onAuthExpired()` | Fired if WebView API calls receive HTTP `401` | Closes WebView, clears session, and routes user to native Login screen. |

---

## 3. Android -> WebView (`window.VehicleStudioBridge`)

Exposed by `web/src/lib/android-bridge.ts` so native Android can invoke web actions via `webView.evaluateJavascript(...)`.

| Method Signature | Trigger | WebView Behavior |
| :--- | :--- | :--- |
| `handleNativeBackPress()` | User presses Android hardware/gesture Back | State machine priority: (1) Close Export modal -> (2) Close AI Style bar -> (3) Collapse expanded Vaul drawer to peek -> (4) Call `AndroidBridge.onBackHandled(false)` at root. |
| `updateAuthToken(newToken: string)` | Native silent token refresh | Updates in-memory auth header for API requests without reloading the 3D scene. |

---

## 4. Fallback Behavior in Desktop Browser (Phase 1 Dev Mode)

When `typeof window.AndroidBridge === "undefined"` (running `npm run dev` in Chrome DevTools at `390x844`):
- `web/src/lib/android-bridge.ts` logs bridge calls to `console.debug("[MockAndroidBridge]", ...)`.
- `safeAreaTop` defaults to `16px` and `safeAreaBottom` defaults to `16px`.
- Mock data from `shared/mocks/` is loaded automatically so UI/UX can be developed and polished independently of Android.
