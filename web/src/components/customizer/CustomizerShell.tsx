"use client";

import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import { toast } from "sonner";
import type {
  AnchorOverride,
  CustomizerVehicle,
  KitPreset,
  SavedBuild,
  ZonePaint,
} from "@/types/studio";
import {
  getAiStyleChips,
  getCompatibleSlots,
  getPrimaryZoneKey,
  getZoneLabel,
  type AiStylePreset,
} from "@/lib/mock-data";
import {
  AndroidBridgeClient,
  applySafeAreaInsets,
  getStudioInitPayload,
  hasNativeAndroidBridge,
  registerVehicleStudioBridge,
} from "@/lib/android-bridge";
import { StudioStage } from "./StudioStage";
import { TopHud } from "./TopHud";
import { AiStyleBar } from "./AiStyleBar";
import { CustomizerDock, type DockTabId } from "./CustomizerDock";
import { ExportModal } from "./ExportModal";

interface CustomizerShellProps {
  vehicle: CustomizerVehicle;
  initialBuild?: SavedBuild;
}

export function CustomizerShell({ vehicle, initialBuild }: CustomizerShellProps) {
  const router = useRouter();
  const primaryZone = getPrimaryZoneKey(vehicle);
  const aiChips = useMemo(
    () => getAiStyleChips(vehicle.vehicle_type),
    [vehicle.vehicle_type]
  );
  const compatibleSlots = useMemo(() => getCompatibleSlots(vehicle), [vehicle]);

  // Initial state hydrated from SavedBuild when present
  const [zonePaints, setZonePaints] = useState<Record<string, ZonePaint>>(() => {
    const base = { ...vehicle.default_paints };
    if (initialBuild?.zone_paints) {
      return { ...base, ...initialBuild.zone_paints };
    }
    return base;
  });

  const [selectedZone, setSelectedZone] = useState<string>(primaryZone);
  const [activeParts, setActiveParts] = useState<Record<string, string>>(
    () => ({ ...(initialBuild?.active_parts ?? {}) })
  );
  const [activeKitId, setActiveKitId] = useState<string | null>(
    initialBuild?.active_kit_id ?? null
  );
  const [anchorOverrides, setAnchorOverrides] = useState<
    Record<string, AnchorOverride>
  >(() => ({ ...(initialBuild?.anchor_overrides ?? {}) }));

  const [activeTab, setActiveTab] = useState<DockTabId>("paint");
  const [activeSlot, setActiveSlot] = useState<string>(compatibleSlots[0] ?? "");
  const [snapPoint, setSnapPoint] = useState<number | string | null>(0.38);
  const [isAiBarOpen, setIsAiBarOpen] = useState(false);
  const [isExportOpen, setIsExportOpen] = useState(false);
  const [isDirty, setIsDirty] = useState(false);
  const [cameraResetCount, setCameraResetCount] = useState(0);

  // Refs so Window bridge handler always reads fresh UI state
  const stateRef = useRef({
    isExportOpen,
    isAiBarOpen,
    snapPoint,
  });
  stateRef.current = { isExportOpen, isAiBarOpen, snapPoint };

  // Lock viewport scroll only while the customizer is mounted so `/` stays scrollable
  useEffect(() => {
    const html = document.documentElement;
    const body = document.body;
    const prevHtmlOverflow = html.style.overflow;
    const prevBodyOverflow = body.style.overflow;
    const prevBodyOverscroll = body.style.overscrollBehavior;

    html.style.overflow = "hidden";
    body.style.overflow = "hidden";
    body.style.overscrollBehavior = "none";

    return () => {
      html.style.overflow = prevHtmlOverflow;
      body.style.overflow = prevBodyOverflow;
      body.style.overscrollBehavior = prevBodyOverscroll;
    };
  }, []);

  // Hydrate init payload, apply safe-area insets, and fire onViewerReady()
  useEffect(() => {
    const payload = getStudioInitPayload({
      vehicleId: vehicle.id,
      buildId: initialBuild?.id ?? null,
      sourceType: vehicle.source_type,
    });
    applySafeAreaInsets(payload.safeAreaTop, payload.safeAreaBottom);

    const rafId = requestAnimationFrame(() => {
      AndroidBridgeClient.onViewerReady();
    });
    return () => cancelAnimationFrame(rafId);
  }, [vehicle.id, vehicle.source_type, initialBuild?.id]);

  // Notify native Android whenever dirty state flips
  useEffect(() => {
    AndroidBridgeClient.onDirtyStateChange(isDirty);
  }, [isDirty]);

  // Register window.VehicleStudioBridge per docs/BRIDGE_CONTRACT.md
  useEffect(() => {
    return registerVehicleStudioBridge({
      onBackPress: () => {
        const s = stateRef.current;
        // 1) Close Export modal
        if (s.isExportOpen) {
          setIsExportOpen(false);
          return true;
        }
        // 2) Close AI Style bar
        if (s.isAiBarOpen) {
          setIsAiBarOpen(false);
          return true;
        }
        // 3) Collapse expanded Vaul drawer to peek (0.20)
        if (typeof s.snapPoint === "number" && s.snapPoint > 0.38) {
          setSnapPoint(0.2);
          return true;
        }
        // 4) At root state -> let Android handle unsaved prompt or exit
        return false;
      },
      onTokenUpdate: () => {
        toast.info("Session refreshed silently");
      },
    });
  }, []);

  const handleChangePaint = useCallback(
    (zone: string, patch: Partial<ZonePaint>) => {
      setZonePaints((prev) => {
        const current = prev[zone] ?? prev[primaryZone] ?? { hex: "#8A909E", finish: "gloss" };
        // Ensure Carbon is never applied to Scanned vehicles
        const nextFinish =
          vehicle.source_type === "scan" && patch.finish === "carbon"
            ? "matte"
            : (patch.finish ?? current.finish);
        return {
          ...prev,
          [zone]: {
            hex: patch.hex ?? current.hex,
            finish: nextFinish,
          },
        };
      });
      setActiveKitId(null);
      setIsDirty(true);
    },
    [primaryZone, vehicle.source_type]
  );

  const handleEquipPart = useCallback((slot: string, partId: string | null) => {
    setActiveParts((prev) => {
      const next = { ...prev };
      if (!partId) {
        delete next[slot];
      } else {
        next[slot] = partId;
      }
      return next;
    });
    setActiveKitId(null);
    setIsDirty(true);
  }, []);

  const handleChangeAnchorOverride = useCallback(
    (slot: string, next: AnchorOverride) => {
      setAnchorOverrides((prev) => ({ ...prev, [slot]: next }));
      setIsDirty(true);
    },
    []
  );

  const handleApplyKit = useCallback(
    (kit: KitPreset) => {
      if (vehicle.source_type === "scan") {
        const firstPaint = Object.values(kit.zone_paints)[0] ?? {
          hex: "#64748B",
          finish: "matte",
        };
        setZonePaints({
          unified_body: {
            hex: firstPaint.hex,
            finish: firstPaint.finish === "carbon" ? "matte" : firstPaint.finish,
          },
        });
      } else {
        setZonePaints((prev) => ({ ...prev, ...kit.zone_paints }));
      }
      setActiveParts({ ...kit.active_parts });
      setActiveKitId(kit.id);
      setIsDirty(true);
      toast.success(`Applied ${kit.display_name}`, {
        description: kit.summary,
      });
    },
    [vehicle.source_type]
  );

  const handleApplyAiPreset = useCallback(
    (preset: AiStylePreset) => {
      const safeFinish =
        vehicle.source_type === "scan" && preset.finish === "carbon"
          ? "matte"
          : preset.finish;

      if (vehicle.source_type === "scan") {
        setZonePaints({
          unified_body: { hex: preset.hex, finish: safeFinish },
        });
      } else if (vehicle.vehicle_type === "car") {
        setZonePaints((prev) => ({
          ...prev,
          body_main: { hex: preset.hex, finish: safeFinish },
          roof: { hex: preset.accentHex, finish: "gloss" },
          rims: { hex: preset.rimHex, finish: "metallic" },
        }));
      } else {
        setZonePaints((prev) => ({
          ...prev,
          fuel_tank: { hex: preset.hex, finish: safeFinish },
          front_fairing: { hex: preset.hex, finish: safeFinish },
          frame_accents: { hex: preset.accentHex, finish: "gloss" },
          wheels: { hex: preset.rimHex, finish: "gloss" },
        }));
      }
      setActiveKitId(null);
      setIsDirty(true);
      toast.success(`AI Style applied: ${preset.label}`, {
        description: `${preset.hex.toUpperCase()} · ${safeFinish.toUpperCase()}`,
      });
    },
    [vehicle.source_type, vehicle.vehicle_type]
  );

  const handleSubmitAiPrompt = useCallback(
    (prompt: string) => {
      const lower = prompt.toLowerCase();
      let hex = "#1E3A8A";
      let finish: ZonePaint["finish"] = "metallic";

      if (lower.includes("red") || lower.includes("crimson") || lower.includes("track")) {
        hex = "#DC2626";
      } else if (lower.includes("green") || lower.includes("emerald")) {
        hex = "#065F46";
      } else if (lower.includes("grey") || lower.includes("gray") || lower.includes("nardo") || lower.includes("stealth")) {
        hex = "#64748B";
      } else if (lower.includes("black") || lower.includes("obsidian") || lower.includes("dark")) {
        hex = "#0F172A";
      } else if (lower.includes("cyan") || lower.includes("cyber")) {
        hex = "#06B6D4";
      } else if (lower.includes("gold") || lower.includes("bronze")) {
        hex = "#78350F";
      } else if (lower.includes("purple") || lower.includes("violet")) {
        hex = "#7C3AED";
      } else if (lower.includes("white")) {
        hex = "#F8FAFC";
      } else if (lower.includes("orange") || lower.includes("amber")) {
        hex = "#EA580C";
      }

      if (lower.includes("matte") || lower.includes("satin") || lower.includes("stealth")) {
        finish = "matte";
      } else if (lower.includes("carbon") && vehicle.source_type === "stock") {
        finish = "carbon";
      } else if (lower.includes("gloss")) {
        finish = "gloss";
      }

      handleApplyAiPreset({
        id: "custom_prompt",
        label: prompt.length > 26 ? `${prompt.slice(0, 26)}…` : prompt,
        prompt,
        hex,
        finish,
        accentHex: "#0F172A",
        rimHex: "#334155",
      });
    },
    [handleApplyAiPreset, vehicle.source_type]
  );

  const handleSave = useCallback(() => {
    const primaryPaint = zonePaints[primaryZone] ?? { hex: "#8A909E", finish: "gloss" };
    const savedPayload: SavedBuild = {
      id: initialBuild?.id ?? `build_local_${Date.now()}`,
      build_name:
        initialBuild?.build_name ??
        `${vehicle.model} Custom (${primaryPaint.finish.toUpperCase()})`,
      vehicle_id: vehicle.id,
      source_type: vehicle.source_type,
      vehicle_type: vehicle.vehicle_type,
      primary_swatch: primaryPaint.hex,
      primary_finish: primaryPaint.finish,
      active_kit_id: activeKitId,
      zone_paints: zonePaints,
      active_parts: activeParts,
      ...(vehicle.source_type === "scan" && Object.keys(anchorOverrides).length > 0
        ? { anchor_overrides: anchorOverrides }
        : {}),
      thumbnail_url: initialBuild?.thumbnail_url ?? "",
      updated_at: new Date().toISOString(),
    };

    AndroidBridgeClient.onBuildSaved(JSON.stringify(savedPayload));
    setIsDirty(false);
    toast.success("Build saved to My Garage", {
      description: `${savedPayload.build_name} · ${primaryPaint.hex.toUpperCase()}`,
    });
  }, [
    activeKitId,
    activeParts,
    anchorOverrides,
    initialBuild,
    primaryZone,
    vehicle,
    zonePaints,
  ]);

  const handleBack = useCallback(() => {
    if (isExportOpen) {
      setIsExportOpen(false);
      return;
    }
    if (isAiBarOpen) {
      setIsAiBarOpen(false);
      return;
    }
    if (hasNativeAndroidBridge()) {
      AndroidBridgeClient.onBackHandled(false);
    } else {
      router.push("/");
    }
  }, [isAiBarOpen, isExportOpen, router]);

  const numericSnap = typeof snapPoint === "number" ? snapPoint : 0.38;

  const handleStageZoneSelect = useCallback(
    (zone: string) => {
      setSelectedZone(zone);
      setActiveTab("paint");
      toast.info(`Zone selected: ${getZoneLabel(zone)}`, { duration: 1100 });
    },
    []
  );

  return (
    <main className="relative h-dvh w-full select-none overflow-hidden overscroll-none bg-[#07080A]">
      <StudioStage
        vehicle={vehicle}
        zonePaints={zonePaints}
        selectedZone={selectedZone}
        onSelectZone={handleStageZoneSelect}
        activeParts={activeParts}
        anchorOverrides={anchorOverrides}
        resetSignal={cameraResetCount}
        onResetCamera={() => {
          setCameraResetCount((c) => c + 1);
          toast.info("Camera reset", { duration: 900 });
        }}
        bottomOffsetFraction={numericSnap}
        highlightSlot={activeTab === "parts" ? activeSlot : null}
      />

      <TopHud
        vehicle={vehicle}
        isDirty={isDirty}
        isAiBarOpen={isAiBarOpen}
        onBack={handleBack}
        onToggleAiBar={() => setIsAiBarOpen((prev) => !prev)}
        onOpenExport={() => setIsExportOpen(true)}
        onSave={handleSave}
      />

      <AiStyleBar
        open={isAiBarOpen}
        chips={aiChips}
        bottomOffsetFraction={numericSnap}
        onApplyPreset={handleApplyAiPreset}
        onSubmitPrompt={handleSubmitAiPrompt}
        onClose={() => setIsAiBarOpen(false)}
      />

      <CustomizerDock
        vehicle={vehicle}
        activeTab={activeTab}
        onTabChange={setActiveTab}
        snapPoint={snapPoint}
        onSnapChange={setSnapPoint}
        zonePaints={zonePaints}
        selectedZone={selectedZone}
        onSelectZone={setSelectedZone}
        onChangePaint={handleChangePaint}
        activeParts={activeParts}
        anchorOverrides={anchorOverrides}
        activeSlot={activeSlot}
        onSelectSlot={setActiveSlot}
        onEquipPart={handleEquipPart}
        onChangeAnchorOverride={handleChangeAnchorOverride}
        activeKitId={activeKitId}
        onApplyKit={handleApplyKit}
        aiChips={aiChips}
        onApplyAiPreset={handleApplyAiPreset}
        onSubmitAiPrompt={handleSubmitAiPrompt}
      />

      <ExportModal
        open={isExportOpen}
        onOpenChange={setIsExportOpen}
        vehicle={vehicle}
        zonePaints={zonePaints}
        activeParts={activeParts}
        activeKitId={activeKitId}
        anchorOverrides={anchorOverrides}
      />
    </main>
  );
}
