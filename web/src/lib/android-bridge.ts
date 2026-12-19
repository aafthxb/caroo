"use client";

import type {
  VehicleStudioBridgeInterface,
  VehicleStudioInitPayload,
} from "@/types/studio";

const DEFAULT_INIT_PAYLOAD: VehicleStudioInitPayload = {
  authToken: "dev_mock_jwt_token",
  userId: "usr_demo_001",
  vehicleId: "",
  buildId: null,
  sourceType: "stock",
  safeAreaTop: 16,
  safeAreaBottom: 16,
  appVersion: "0.1",
};

let inMemoryAuthToken = DEFAULT_INIT_PAYLOAD.authToken;

export function getInMemoryAuthToken(): string {
  return inMemoryAuthToken;
}

export function getStudioInitPayload(fallback?: {
  vehicleId?: string;
  buildId?: string | null;
  sourceType?: "stock" | "scan";
}): VehicleStudioInitPayload {
  if (typeof window === "undefined") {
    return {
      ...DEFAULT_INIT_PAYLOAD,
      vehicleId: fallback?.vehicleId ?? "",
      buildId: fallback?.buildId ?? null,
      sourceType: fallback?.sourceType ?? "stock",
    };
  }

  const injected = window.__VEHICLE_STUDIO_INIT__;
  const merged: VehicleStudioInitPayload = {
    authToken: injected?.authToken ?? DEFAULT_INIT_PAYLOAD.authToken,
    userId: injected?.userId ?? DEFAULT_INIT_PAYLOAD.userId,
    vehicleId: injected?.vehicleId || fallback?.vehicleId || "",
    buildId:
      injected?.buildId !== undefined
        ? injected.buildId
        : (fallback?.buildId ?? null),
    sourceType: injected?.sourceType ?? fallback?.sourceType ?? "stock",
    safeAreaTop:
      typeof injected?.safeAreaTop === "number"
        ? injected.safeAreaTop
        : DEFAULT_INIT_PAYLOAD.safeAreaTop,
    safeAreaBottom:
      typeof injected?.safeAreaBottom === "number"
        ? injected.safeAreaBottom
        : DEFAULT_INIT_PAYLOAD.safeAreaBottom,
    appVersion: injected?.appVersion ?? DEFAULT_INIT_PAYLOAD.appVersion,
  };

  inMemoryAuthToken = merged.authToken;
  return merged;
}

export function applySafeAreaInsets(topPx: number, bottomPx: number): void {
  if (typeof document === "undefined") return;
  document.documentElement.style.setProperty("--safe-area-top", `${topPx}px`);
  document.documentElement.style.setProperty(
    "--safe-area-bottom",
    `${bottomPx}px`
  );
}

export function hasNativeAndroidBridge(): boolean {
  return (
    typeof window !== "undefined" && typeof window.AndroidBridge !== "undefined"
  );
}

export const AndroidBridgeClient = {
  onViewerReady(): void {
    if (typeof window !== "undefined" && window.AndroidBridge?.onViewerReady) {
      window.AndroidBridge.onViewerReady();
      return;
    }
    console.debug("[MockAndroidBridge] onViewerReady()");
  },

  onDirtyStateChange(isDirty: boolean): void {
    if (
      typeof window !== "undefined" &&
      window.AndroidBridge?.onDirtyStateChange
    ) {
      window.AndroidBridge.onDirtyStateChange(isDirty);
      return;
    }
    console.debug("[MockAndroidBridge] onDirtyStateChange", { isDirty });
  },

  onBackHandled(handled: boolean): void {
    if (typeof window !== "undefined" && window.AndroidBridge?.onBackHandled) {
      window.AndroidBridge.onBackHandled(handled);
      return;
    }
    console.debug("[MockAndroidBridge] onBackHandled", { handled });
  },

  onBuildSaved(buildJson: string): void {
    if (typeof window !== "undefined" && window.AndroidBridge?.onBuildSaved) {
      window.AndroidBridge.onBuildSaved(buildJson);
      return;
    }
    console.debug("[MockAndroidBridge] onBuildSaved", JSON.parse(buildJson));
  },

  onRequestExport(type: "png" | "json", dataUrlOrJson: string): void {
    if (
      typeof window !== "undefined" &&
      window.AndroidBridge?.onRequestExport
    ) {
      window.AndroidBridge.onRequestExport(type, dataUrlOrJson);
      return;
    }
    console.debug("[MockAndroidBridge] onRequestExport", {
      type,
      payloadLength: dataUrlOrJson.length,
    });
  },

  onAuthExpired(): void {
    if (typeof window !== "undefined" && window.AndroidBridge?.onAuthExpired) {
      window.AndroidBridge.onAuthExpired();
      return;
    }
    console.debug("[MockAndroidBridge] onAuthExpired()");
  },

  checkForUpdates(): boolean {
    if (typeof window !== "undefined") {
      if (window.AndroidBridge?.onCheckForUpdates) {
        window.AndroidBridge.onCheckForUpdates();
        return true;
      }
      if (window.AndroidBridge?.checkForUpdates) {
        window.AndroidBridge.checkForUpdates();
        return true;
      }
    }
    console.debug("[MockAndroidBridge] checkForUpdates()");
    return false;
  },
};

export function registerVehicleStudioBridge(handlers: {
  onBackPress: () => boolean;
  onTokenUpdate?: (newToken: string) => void;
}): () => void {
  if (typeof window === "undefined") {
    return () => {};
  }

  const bridge: VehicleStudioBridgeInterface = {
    handleNativeBackPress() {
      const handled = handlers.onBackPress();
      AndroidBridgeClient.onBackHandled(handled);
    },
    updateAuthToken(newToken: string) {
      inMemoryAuthToken = newToken;
      handlers.onTokenUpdate?.(newToken);
      console.debug("[VehicleStudioBridge] updateAuthToken received");
    },
  };

  window.VehicleStudioBridge = bridge;

  return () => {
    if (window.VehicleStudioBridge === bridge) {
      delete window.VehicleStudioBridge;
    }
  };
}
