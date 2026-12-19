"use client";

import React, { useEffect, useMemo, useRef, useState } from "react";
import { motion } from "framer-motion";
import { Contrast, RotateCcw, Sun } from "lucide-react";
import { cn } from "@/lib/utils";
import type {
  AnchorOverride,
  CustomizerVehicle,
  PaintFinish,
  ZonePaint,
} from "@/types/studio";
import { getPrimaryZoneKey, getZoneLabel } from "@/lib/mock-data";

type LightingMode = "studio" | "dramatic";
type AnglePresetId = "three_quarter" | "side" | "high";

const ANGLE_PRESETS: Array<{
  id: AnglePresetId;
  label: string;
  yaw: number;
  pitch: number;
  zoom: number;
}> = [
  { id: "three_quarter", label: "3/4", yaw: -18, pitch: 4, zoom: 1 },
  { id: "side", label: "SIDE", yaw: 0, pitch: 0, zoom: 1.04 },
  { id: "high", label: "TOP", yaw: -28, pitch: 12, zoom: 0.96 },
];

interface StudioStageProps {
  vehicle: CustomizerVehicle;
  zonePaints: Record<string, ZonePaint>;
  selectedZone: string;
  onSelectZone: (zone: string) => void;
  activeParts: Record<string, string>;
  anchorOverrides: Record<string, AnchorOverride>;
  resetSignal: number;
  onResetCamera?: () => void;
  bottomOffsetFraction: number;
  highlightSlot?: string | null;
}

function hexToRgba(hex: string, alpha: number): string {
  const clean = hex.replace("#", "");
  if (clean.length !== 6) return `rgba(255, 255, 255, ${alpha})`;
  const r = parseInt(clean.slice(0, 2), 16);
  const g = parseInt(clean.slice(2, 4), 16);
  const b = parseInt(clean.slice(4, 6), 16);
  if (Number.isNaN(r) || Number.isNaN(g) || Number.isNaN(b)) {
    return `rgba(255, 255, 255, ${alpha})`;
  }
  return `rgba(${r}, ${g}, ${b}, ${alpha})`;
}

function getFinishOverlayOpacity(finish: PaintFinish): number {
  switch (finish) {
    case "gloss":
      return 0.52;
    case "metallic":
      return 0.36;
    case "carbon":
      return 0.92;
    case "matte":
    default:
      return 0.08;
  }
}

export function StudioStage({
  vehicle,
  zonePaints,
  selectedZone,
  onSelectZone,
  activeParts,
  anchorOverrides,
  resetSignal,
  onResetCamera,
  bottomOffsetFraction,
  highlightSlot,
}: StudioStageProps) {
  const [yaw, setYaw] = useState(-18);
  const [pitch, setPitch] = useState(4);
  const [zoom, setZoom] = useState(1);
  const [isDragging, setIsDragging] = useState(false);
  const [lightingMode, setLightingMode] = useState<LightingMode>("studio");
  const [anglePreset, setAnglePreset] = useState<AnglePresetId | null>("three_quarter");

  const dragRef = useRef<{
    active: boolean;
    startX: number;
    startY: number;
    startYaw: number;
    startPitch: number;
    moved: boolean;
  }>({
    active: false,
    startX: 0,
    startY: 0,
    startYaw: -18,
    startPitch: 4,
    moved: false,
  });

  useEffect(() => {
    setYaw(-18);
    setPitch(4);
    setZoom(1);
    setAnglePreset("three_quarter");
  }, [resetSignal]);

  const applyAnglePreset = (preset: (typeof ANGLE_PRESETS)[number]) => {
    setYaw(preset.yaw);
    setPitch(preset.pitch);
    setZoom(preset.zoom);
    setAnglePreset(preset.id);
  };

  const handleResetView = () => {
    setYaw(-18);
    setPitch(4);
    setZoom(1);
    setAnglePreset("three_quarter");
    onResetCamera?.();
  };

  const primaryZone = getPrimaryZoneKey(vehicle);
  const primaryPaint: ZonePaint = zonePaints[primaryZone] ?? {
    hex: "#8A909E",
    finish: "gloss",
  };

  const getPaint = (zone: string): ZonePaint => {
    if (vehicle.source_type === "scan") {
      return primaryPaint;
    }
    return zonePaints[zone] ?? primaryPaint;
  };

  const equippedCount = Object.values(activeParts).filter(Boolean).length;

  const activeOverride = useMemo(() => {
    if (vehicle.source_type !== "scan") return undefined;
    if (highlightSlot && activeParts[highlightSlot]) {
      return anchorOverrides[highlightSlot];
    }
    const firstSlot = Object.keys(activeParts).find((k) => Boolean(activeParts[k]));
    return firstSlot ? anchorOverrides[firstSlot] : undefined;
  }, [vehicle.source_type, highlightSlot, activeParts, anchorOverrides]);

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    dragRef.current = {
      active: true,
      startX: e.clientX,
      startY: e.clientY,
      startYaw: yaw,
      startPitch: pitch,
      moved: false,
    };
    setIsDragging(true);
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!dragRef.current.active) return;
    const dx = e.clientX - dragRef.current.startX;
    const dy = e.clientY - dragRef.current.startY;
    if (Math.abs(dx) > 4 || Math.abs(dy) > 4) {
      dragRef.current.moved = true;
      if (anglePreset !== null) {
        setAnglePreset(null);
      }
    }
    setYaw(Math.max(-55, Math.min(55, dragRef.current.startYaw + dx * 0.28)));
    setPitch(Math.max(-10, Math.min(14, dragRef.current.startPitch - dy * 0.14)));
  };

  const handlePointerUp = () => {
    dragRef.current.active = false;
    setIsDragging(false);
  };

  const handleWheel = (e: React.WheelEvent<HTMLDivElement>) => {
    setZoom((prev) => Math.max(0.84, Math.min(1.24, prev - e.deltaY * 0.0008)));
  };

  const handleZoneClick = (zone: string, e: React.MouseEvent) => {
    if (dragRef.current.moved) return;
    e.stopPropagation();
    if (vehicle.source_type === "stock" && vehicle.editable_zones.includes(zone)) {
      onSelectZone(zone);
    }
  };

  const stageBottomPadding = `${Math.round(Math.min(bottomOffsetFraction, 0.48) * 100)}dvh`;
  const activeZoneInfo = getPaint(selectedZone);
  const isScan = vehicle.source_type === "scan";
  const scanDot = vehicle.quality_tier === "tier_3_partial" ? "#F59E0B" : "#10B981";

  return (
    <div
      className="relative flex h-dvh w-full select-none flex-col items-center justify-center overflow-hidden bg-[#07080A]"
      onPointerDown={handlePointerDown}
      onPointerMove={handlePointerMove}
      onPointerUp={handlePointerUp}
      onPointerLeave={handlePointerUp}
      onWheel={handleWheel}
      style={{
        cursor: isDragging ? "grabbing" : "grab",
        paddingBottom: stageBottomPadding,
        touchAction: "none",
      }}
    >
      {/* Cyclorama: monochrome dark radial spotlight */}
      <div
        className="pointer-events-none absolute inset-0 transition-opacity duration-300"
        style={{
          background:
            lightingMode === "dramatic"
              ? `
                radial-gradient(68% 30% at 50% 4%, rgba(255,255,255,0.14) 0%, rgba(255,255,255,0.02) 48%, transparent 72%),
                radial-gradient(52% 22% at 50% 56%, ${hexToRgba(primaryPaint.hex, 0.08)} 0%, transparent 72%),
                radial-gradient(105% 82% at 50% 44%, transparent 38%, rgba(0,0,0,0.78) 100%),
                #07080A
              `
              : `
                radial-gradient(95% 36% at 50% 0%, rgba(255,255,255,0.10) 0%, rgba(255,255,255,0.025) 55%, transparent 78%),
                radial-gradient(60% 24% at 50% 60%, rgba(255,255,255,0.05) 0%, transparent 72%),
                radial-gradient(60% 22% at 50% 66%, ${hexToRgba(primaryPaint.hex, 0.05)} 0%, transparent 75%),
                radial-gradient(130% 95% at 50% 45%, transparent 50%, rgba(0,0,0,0.62) 100%),
                #07080A
              `,
        }}
      />

      {/* Corner floating studio toggles */}
      <div
        className="pointer-events-none absolute inset-x-3 z-20 flex items-center justify-between gap-2"
        style={{ top: "calc(var(--safe-area-top, 16px) + 64px)" }}
        onPointerDown={(e) => e.stopPropagation()}
      >
        <motion.button
          type="button"
          whileTap={{ scale: 0.96 }}
          onClick={() =>
            setLightingMode((prev) => (prev === "studio" ? "dramatic" : "studio"))
          }
          aria-label="Toggle studio lighting"
          className="font-mono-tech pointer-events-auto flex h-7 items-center gap-1.5 rounded-[6px] border border-[#1F2229] bg-[#0F1115]/90 px-2.5 text-[10px] uppercase text-[#919093] backdrop-blur-sm transition-colors hover:border-[#2D3133] hover:text-[#F8FAFC]"
        >
          {lightingMode === "studio" ? (
            <Sun className="h-3 w-3" strokeWidth={1.5} />
          ) : (
            <Contrast className="h-3 w-3" strokeWidth={1.5} />
          )}
          {lightingMode === "studio" ? "STUDIO" : "LOW-KEY"}
        </motion.button>

        <div className="pointer-events-auto flex items-center gap-0.5 rounded-[6px] border border-[#1F2229] bg-[#0F1115]/90 p-0.5 backdrop-blur-sm">
          {ANGLE_PRESETS.map((preset) => {
            const active = anglePreset === preset.id;
            return (
              <motion.button
                key={preset.id}
                type="button"
                whileTap={{ scale: 0.96 }}
                onClick={() => applyAnglePreset(preset)}
                className={cn(
                  "font-mono-tech rounded-[4px] px-2 py-1 text-[9px] uppercase transition-colors",
                  active
                    ? "bg-[#F8FAFC] font-semibold text-[#07080A]"
                    : "text-[#919093] hover:text-[#F8FAFC]"
                )}
              >
                {preset.label}
              </motion.button>
            );
          })}
          <span className="mx-0.5 h-3.5 w-px bg-[#1F2229]" />
          <motion.button
            type="button"
            whileTap={{ scale: 0.96 }}
            onClick={handleResetView}
            aria-label="Reset camera"
            className="flex h-6 w-6 items-center justify-center rounded-[4px] text-[#919093] transition-colors hover:text-[#F8FAFC]"
          >
            <RotateCcw className="h-3 w-3" strokeWidth={1.5} />
          </motion.button>
        </div>
      </div>

      {/* Softbox reflection streak */}
      <div className="pointer-events-none absolute left-1/2 top-[12%] h-[7px] w-[58%] max-w-[260px] -translate-x-1/2 rounded-full bg-gradient-to-r from-transparent via-white/30 to-transparent blur-[3px]" />
      <div className="pointer-events-none absolute left-1/2 top-[12%] h-px w-[70%] max-w-[320px] -translate-x-1/2 bg-gradient-to-r from-transparent via-white/25 to-transparent" />

      <div
        className="relative flex w-full max-w-[420px] flex-col items-center justify-center px-3"
        style={{ perspective: "920px" }}
      >
        <motion.div
          animate={{ rotateY: yaw * 0.45, rotateX: pitch * 0.5, scale: zoom }}
          transition={
            isDragging
              ? { duration: 0.04, ease: "linear" }
              : { type: "spring", stiffness: 180, damping: 22 }
          }
          className="relative w-full"
          style={{ transformStyle: "preserve-3d" }}
        >
          {/* Floor: spotlight pool + hairline turntable rings */}
          <div className="pointer-events-none absolute bottom-[4%] left-1/2 h-[34%] w-[96%] -translate-x-1/2">
            <svg viewBox="0 0 400 120" className="h-full w-full overflow-visible">
              <defs>
                <radialGradient id="floorLight" cx="50%" cy="50%" r="50%">
                  <stop offset="0%" stopColor="#FFF4E6" stopOpacity="0.16" />
                  <stop offset="60%" stopColor="#FFF4E6" stopOpacity="0.04" />
                  <stop offset="100%" stopColor="#07080A" stopOpacity="0" />
                </radialGradient>
              </defs>
              <ellipse cx="200" cy="64" rx="190" ry="46" fill="url(#floorLight)" />
              <ellipse cx="200" cy="64" rx="172" ry="38" fill="none" stroke="rgba(255,255,255,0.07)" strokeWidth="1" />
              <ellipse
                cx="200"
                cy="64"
                rx="138"
                ry="28"
                fill="none"
                stroke="rgba(255,255,255,0.08)"
                strokeWidth="1"
                strokeDasharray={isScan ? "3 5" : undefined}
              />
            </svg>
          </div>

          {/* Vehicle Silhouette Visualizer */}
          {vehicle.vehicle_type === "car" ? (
            <CarStudioSilhouette
              vehicle={vehicle}
              getPaint={getPaint}
              selectedZone={selectedZone}
              onZoneClick={handleZoneClick}
              activeParts={activeParts}
              activeOverride={activeOverride}
              highlightSlot={highlightSlot}
            />
          ) : (
            <BikeStudioSilhouette
              vehicle={vehicle}
              getPaint={getPaint}
              selectedZone={selectedZone}
              onZoneClick={handleZoneClick}
              activeParts={activeParts}
              activeOverride={activeOverride}
              highlightSlot={highlightSlot}
            />
          )}
        </motion.div>

        {/* Micro-telemetry */}
        <div className="pointer-events-none mt-2 flex w-full flex-col items-center gap-1.5 px-4">
          <div className="font-mono-tech flex flex-wrap items-center justify-center gap-x-3 gap-y-1 text-[10px] uppercase text-[#77777A]">
            <span>YAW {Math.round(yaw).toString().padStart(3, " ")}°</span>
            <span className="flex items-center gap-1.5 text-[#919093]">
              <span
                className="h-2 w-2 rounded-full border border-white/25"
                style={{ backgroundColor: activeZoneInfo.hex }}
              />
              {isScan ? "BODY" : getZoneLabel(selectedZone).toUpperCase()} {activeZoneInfo.hex.toUpperCase()}
            </span>
            <span>{activeZoneInfo.finish}</span>
            <span>
              {equippedCount} PART{equippedCount === 1 ? "" : "S"}
            </span>
          </div>
          {isScan ? (
            <div className="font-mono-tech flex items-center gap-1.5 text-[10px] uppercase text-[#919093]">
              <span className="h-1.5 w-1.5 rounded-full" style={{ backgroundColor: scanDot }} />
              {vehicle.quality_badge ?? "Clean Scan"}
              {typeof vehicle.confidence === "number"
                ? ` · ${Math.round(vehicle.confidence * 100)}% MATCH`
                : ""}
            </div>
          ) : (
            <div className="font-mono-tech text-[10px] uppercase text-[#77777A]/80">
              Drag to orbit · tap a zone to paint
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

interface SilhouetteProps {
  vehicle: CustomizerVehicle;
  getPaint: (zone: string) => ZonePaint;
  selectedZone: string;
  onZoneClick: (zone: string, e: React.MouseEvent) => void;
  activeParts: Record<string, string>;
  activeOverride?: AnchorOverride;
  highlightSlot?: string | null;
}

function CarStudioSilhouette({
  vehicle,
  getPaint,
  selectedZone,
  onZoneClick,
  activeParts,
  activeOverride,
  highlightSlot,
}: SilhouetteProps) {
  const isScan = vehicle.source_type === "scan";
  const body = getPaint("body_main");
  const roof = getPaint("roof");
  const hood = getPaint("hood");
  const rims = getPaint("rims");
  const calipers = getPaint("brake_calipers");
  const tint = getPaint("window_tint");

  // Subtle silhouette geometry variations by body style
  const bodyPath = useMemo(() => {
    switch (vehicle.body_style) {
      case "hatchback":
        return {
          chassis:
            "M44,146 L48,118 Q54,106 72,102 L120,94 L152,58 Q162,48 184,48 L286,48 Q310,48 318,74 L328,112 L346,120 Q356,126 356,144 L350,152 L50,152 Z",
          roof: "M138,60 L152,50 Q162,46 184,46 L284,46 Q304,46 314,62 L292,66 L142,66 Z",
          hood: "M48,118 Q56,104 78,100 L122,93 L126,102 L54,122 Z",
          glass:
            "M128,94 L156,62 Q164,55 184,55 L282,55 Q298,55 304,70 L312,96 L128,96 Z",
          spoilerAnchor: { x: 312, y: 48 },
          railsAnchor: { x: 224, y: 44 },
          lipAnchor: { x: 56, y: 152 },
        };
      case "suv":
        return {
          chassis:
            "M42,146 L44,112 Q50,96 72,92 L126,88 L158,52 Q168,44 190,44 L306,44 Q326,46 334,74 L344,112 L356,120 Q360,132 356,146 L346,154 L48,154 Z",
          roof: "M150,52 Q164,42 190,42 L306,42 Q324,44 330,60 L306,62 L152,62 Z",
          hood: "M44,110 Q52,94 74,91 L126,86 L130,96 L48,114 Z",
          glass:
            "M136,88 L162,56 Q172,50 192,50 L302,50 Q316,52 322,70 L328,92 L136,92 Z",
          spoilerAnchor: { x: 326, y: 46 },
          railsAnchor: { x: 238, y: 40 },
          lipAnchor: { x: 54, y: 154 },
        };
      case "coupe":
        return {
          chassis:
            "M40,148 L46,124 Q58,108 92,102 L144,96 L186,64 Q202,56 228,58 L286,70 L338,98 Q354,106 356,130 L352,148 L48,152 Z",
          roof: "M176,66 Q198,54 228,56 L276,68 L266,74 L182,72 Z",
          hood: "M48,122 Q66,105 98,100 L146,94 L148,103 L54,126 Z",
          glass:
            "M152,96 L188,69 Q204,63 226,65 L278,76 L296,94 L152,98 Z",
          spoilerAnchor: { x: 336, y: 86 },
          railsAnchor: { x: 224, y: 54 },
          lipAnchor: { x: 48, y: 150 },
        };
      case "sedan":
      default:
        return {
          chassis:
            "M40,148 L46,120 Q56,104 88,100 L138,95 L176,62 Q192,54 222,54 L268,54 Q288,56 306,82 L344,104 Q358,112 358,132 L352,148 L48,152 Z",
          roof: "M166,64 Q186,52 222,52 L268,52 Q284,54 294,68 L272,70 L170,70 Z",
          hood: "M46,118 Q60,103 90,99 L140,94 L142,103 L52,123 Z",
          glass:
            "M146,95 L180,66 Q194,60 220,60 L264,60 Q280,62 292,84 L302,96 L146,97 Z",
          spoilerAnchor: { x: 338, y: 92 },
          railsAnchor: { x: 224, y: 50 },
          lipAnchor: { x: 48, y: 150 },
        };
    }
  }, [vehicle.body_style]);

  const tx = (activeOverride?.x ?? 0) * 60;
  const ty = -(activeOverride?.y ?? 0) * 60;
  const tScale = activeOverride?.scale ?? 1;

  const isSelected = (zone: string) => !isScan && selectedZone === zone;
  const strokeFor = (zone: string) =>
    isSelected(zone) ? "#F8FAFC" : isScan ? "#F8FAFC" : "rgba(248,250,252,0.16)";

  return (
    <svg viewBox="0 0 400 205" className="relative z-10 h-auto w-full drop-shadow-[0_24px_38px_rgba(0,0,0,0.85)]">
      <defs>
        <pattern
          id="carbonWeave"
          width="8"
          height="8"
          patternUnits="userSpaceOnUse"
          patternTransform="rotate(45)"
        >
          <rect width="8" height="8" fill="#101319" />
          <rect width="4" height="4" fill="#1F2430" />
          <rect x="4" y="4" width="4" height="4" fill="#1A1F29" />
        </pattern>
        <linearGradient id="glossSpec" x1="0%" y1="0%" x2="0%" y2="100%">
          <stop offset="0%" stopColor="#FFFFFF" stopOpacity="0.46" />
          <stop offset="32%" stopColor="#FFFFFF" stopOpacity="0.12" />
          <stop offset="52%" stopColor="#000000" stopOpacity="0.06" />
          <stop offset="100%" stopColor="#000000" stopOpacity="0.38" />
        </linearGradient>
        <linearGradient id="metallicSheen" x1="0%" y1="0%" x2="100%" y2="65%">
          <stop offset="0%" stopColor="#FFFFFF" stopOpacity="0.28" />
          <stop offset="38%" stopColor="#8A909E" stopOpacity="0.08" />
          <stop offset="62%" stopColor="#FFFFFF" stopOpacity="0.34" />
          <stop offset="100%" stopColor="#000000" stopOpacity="0.32" />
        </linearGradient>
        <pattern id="scanGrid" width="14" height="14" patternUnits="userSpaceOnUse">
          <path
            d="M 14 0 L 0 0 0 14"
            fill="none"
            stroke="#F8FAFC"
            strokeWidth="0.6"
            strokeOpacity="0.12"
          />
        </pattern>
      </defs>

      {/* Main shadow */}
      <ellipse cx="202" cy="164" rx="158" ry="11" fill="#000000" fillOpacity="0.7" />

      {/* Main Body */}
      <g onClick={(e) => onZoneClick("body_main", e)} className="cursor-pointer">
        <path
          d={bodyPath.chassis}
          fill={body.finish === "carbon" ? "url(#carbonWeave)" : body.hex}
          stroke={strokeFor("body_main")}
          strokeWidth={isSelected("body_main") ? 2.2 : isScan ? 1.4 : 1.1}
          strokeDasharray={isScan ? "5 3" : undefined}
        />
        <path
          d={bodyPath.chassis}
          fill={body.finish === "metallic" ? "url(#metallicSheen)" : "url(#glossSpec)"}
          fillOpacity={getFinishOverlayOpacity(body.finish)}
          className="pointer-events-none"
        />
        {isScan && (
          <path
            d={bodyPath.chassis}
            fill="url(#scanGrid)"
            className="pointer-events-none"
          />
        )}
      </g>

      {/* Hood */}
      <g onClick={(e) => onZoneClick("hood", e)} className="cursor-pointer">
        <path
          d={bodyPath.hood}
          fill={hood.finish === "carbon" ? "url(#carbonWeave)" : hood.hex}
          stroke={strokeFor("hood")}
          strokeWidth={isSelected("hood") ? 2.2 : 1}
        />
        {hood.finish !== "carbon" && (
          <path
            d={bodyPath.hood}
            fill={hood.finish === "metallic" ? "url(#metallicSheen)" : "url(#glossSpec)"}
            fillOpacity={getFinishOverlayOpacity(hood.finish)}
            className="pointer-events-none"
          />
        )}
      </g>

      {/* Roof */}
      <g onClick={(e) => onZoneClick("roof", e)} className="cursor-pointer">
        <path
          d={bodyPath.roof}
          fill={roof.finish === "carbon" ? "url(#carbonWeave)" : roof.hex}
          stroke={strokeFor("roof")}
          strokeWidth={isSelected("roof") ? 2.2 : 1}
        />
        {roof.finish !== "carbon" && (
          <path
            d={bodyPath.roof}
            fill={roof.finish === "metallic" ? "url(#metallicSheen)" : "url(#glossSpec)"}
            fillOpacity={getFinishOverlayOpacity(roof.finish)}
            className="pointer-events-none"
          />
        )}
      </g>

      {/* Windows / Tint */}
      <g onClick={(e) => onZoneClick("window_tint", e)} className="cursor-pointer">
        <path
          d={bodyPath.glass}
          fill={isScan ? "#101621" : tint.hex}
          fillOpacity={isScan ? 0.78 : 0.88}
          stroke={strokeFor("window_tint")}
          strokeWidth={isSelected("window_tint") ? 2 : 1}
        />
        <line x1="214" y1="57" x2="210" y2="96" stroke="#07080A" strokeWidth="4" />
        <path
          d="M158,68 L206,62 L192,92 L148,93 Z"
          fill="#FFFFFF"
          fillOpacity="0.08"
          className="pointer-events-none"
        />
      </g>

      {/* Subtle character line & headlights */}
      <path
        d="M84,121 Q196,115 322,122"
        fill="none"
        stroke="#FFFFFF"
        strokeOpacity="0.18"
        strokeWidth="1.2"
        className="pointer-events-none"
      />
      <path
        d="M46,120 L74,115 L68,125 L45,127 Z"
        fill="#E0F2FE"
        fillOpacity="0.9"
        className="pointer-events-none"
      />
      <path
        d="M342,108 L355,118 L345,126 L334,116 Z"
        fill="#E11D48"
        fillOpacity="0.92"
        className="pointer-events-none"
      />

      {/* Equipped Part: Roof Rails */}
      {activeParts.roof_rails && (
        <g
          transform={
            highlightSlot === "roof_rails" && isScan
              ? `translate(${tx}, ${ty})`
              : undefined
          }
          className="pointer-events-none"
        >
          <g
            transform={`translate(${bodyPath.railsAnchor.x}, ${bodyPath.railsAnchor.y}) scale(${
              highlightSlot === "roof_rails" && isScan ? tScale : 1
            }) translate(${-bodyPath.railsAnchor.x}, ${-bodyPath.railsAnchor.y})`}
          >
            <path
              d={`M${bodyPath.railsAnchor.x - 56},${bodyPath.railsAnchor.y + 4} L${
                bodyPath.railsAnchor.x - 46
              },${bodyPath.railsAnchor.y - 4} L${
                bodyPath.railsAnchor.x + 56
              },${bodyPath.railsAnchor.y - 4} L${
                bodyPath.railsAnchor.x + 64
              },${bodyPath.railsAnchor.y + 4}`}
              fill="none"
              stroke={highlightSlot === "roof_rails" ? "#F8FAFC" : "#8A909E"}
              strokeWidth="4"
              strokeLinecap="round"
            />
          </g>
        </g>
      )}

      {/* Equipped Part: Spoiler */}
      {activeParts.spoiler && (
        <g
          transform={
            highlightSlot === "spoiler" && isScan
              ? `translate(${tx}, ${ty})`
              : undefined
          }
          className="pointer-events-none"
        >
          <g
            transform={`translate(${bodyPath.spoilerAnchor.x}, ${bodyPath.spoilerAnchor.y}) scale(${
              highlightSlot === "spoiler" && isScan ? tScale : 1
            })`}
          >
            <line x1="-8" y1="6" x2="2" y2="-10" stroke="#1E293B" strokeWidth="3.5" />
            <path
              d="M-12,-14 L22,-8 L16,-2 L-16,-7 Z"
              fill={highlightSlot === "spoiler" ? "#F8FAFC" : "#1F2937"}
              stroke="#8A909E"
              strokeWidth="0.9"
            />
          </g>
        </g>
      )}

      {/* Equipped Part: Front Lip Splitter */}
      {activeParts.front_lip && (
        <g
          transform={
            highlightSlot === "front_lip" && isScan
              ? `translate(${tx}, ${ty})`
              : undefined
          }
          className="pointer-events-none"
        >
          <rect
            x={bodyPath.lipAnchor.x - 24}
            y={bodyPath.lipAnchor.y - 2}
            width="52"
            height="6"
            rx="2"
            fill={highlightSlot === "front_lip" ? "#F8FAFC" : "#0F172A"}
            stroke="#8A909E"
            strokeWidth="0.8"
          />
        </g>
      )}

      {/* Wheels (Front & Rear) */}
      {[106, 294].map((cx) => (
        <g key={cx}>
          <circle cx={cx} cy="150" r="29" fill="#07080A" stroke="#1E293B" strokeWidth="2" />
          <circle cx={cx} cy="150" r="24" fill="#14171D" />
          {/* Brake Caliper */}
          <g onClick={(e) => onZoneClick("brake_calipers", e)} className="cursor-pointer">
            <path
              d={`M${cx - 12},${150 - 7} A14,14 0 0,1 ${cx - 5},${150 - 13} L${cx - 3},${
                150 - 6
              } A7,7 0 0,0 ${cx - 7},${150 - 3} Z`}
              fill={calipers.hex}
              stroke={isSelected("brake_calipers") ? "#F8FAFC" : "rgba(255,255,255,0.2)"}
              strokeWidth={isSelected("brake_calipers") ? 1.8 : 0.7}
            />
          </g>
          {/* Rim / Alloy Spokes */}
          <g onClick={(e) => onZoneClick("rims", e)} className="cursor-pointer">
            <circle
              cx={cx}
              cy="150"
              r="18"
              fill="none"
              stroke={isScan ? "#64748B" : rims.hex}
              strokeWidth={activeParts.wheels ? 4.2 : 3.2}
            />
            {Array.from({ length: activeParts.wheels ? 8 : 5 }).map((_, i, arr) => {
              const angle = (i * 360) / arr.length;
              return (
                <line
                  key={angle}
                  x1={cx}
                  y1="150"
                  x2={cx + Math.cos((angle * Math.PI) / 180) * 17}
                  y2={150 + Math.sin((angle * Math.PI) / 180) * 17}
                  stroke={isScan ? "#64748B" : rims.hex}
                  strokeWidth={activeParts.wheels ? 2.4 : 3.2}
                  strokeLinecap="round"
                />
              );
            })}
            <circle
              cx={cx}
              cy="150"
              r="4.5"
              fill={isSelected("rims") ? "#F8FAFC" : "#CBD5E1"}
            />
          </g>
        </g>
      ))}
    </svg>
  );
}

function BikeStudioSilhouette({
  vehicle,
  getPaint,
  selectedZone,
  onZoneClick,
  activeParts,
  activeOverride,
  highlightSlot,
}: SilhouetteProps) {
  const isScan = vehicle.source_type === "scan";
  const tank = getPaint("fuel_tank");
  const fairing = getPaint("front_fairing");
  const fenders = getPaint("fenders");
  const frame = getPaint("frame_accents");
  const wheels = getPaint("wheels");

  const tx = (activeOverride?.x ?? 0) * 60;
  const ty = -(activeOverride?.y ?? 0) * 60;
  const tScale = activeOverride?.scale ?? 1;

  const isSelected = (zone: string) => !isScan && selectedZone === zone;
  const strokeFor = (zone: string) =>
    isSelected(zone) ? "#F8FAFC" : isScan ? "#F8FAFC" : "rgba(248,250,252,0.18)";

  return (
    <svg viewBox="0 0 400 215" className="relative z-10 h-auto w-full drop-shadow-[0_24px_38px_rgba(0,0,0,0.85)]">
      <defs>
        <pattern
          id="bikeCarbonWeave"
          width="8"
          height="8"
          patternUnits="userSpaceOnUse"
          patternTransform="rotate(45)"
        >
          <rect width="8" height="8" fill="#101319" />
          <rect width="4" height="4" fill="#1F2430" />
          <rect x="4" y="4" width="4" height="4" fill="#1A1F29" />
        </pattern>
        <pattern id="bikeScanGrid" width="14" height="14" patternUnits="userSpaceOnUse">
          <path
            d="M 14 0 L 0 0 0 14"
            fill="none"
            stroke="#F8FAFC"
            strokeWidth="0.6"
            strokeOpacity="0.12"
          />
        </pattern>
      </defs>

      <ellipse cx="200" cy="182" rx="140" ry="10" fill="#000000" fillOpacity="0.72" />

      {/* Wheels */}
      {[106, 294].map((cx) => (
        <g key={cx} onClick={(e) => onZoneClick("wheels", e)} className="cursor-pointer">
          <circle cx={cx} cy="144" r="36" fill="none" stroke="#07080A" strokeWidth="12" />
          <circle cx={cx} cy="144" r="36" fill="none" stroke="#1E293B" strokeWidth="2" />
          <circle
            cx={cx}
            cy="144"
            r="27"
            fill="none"
            stroke={isScan ? "#64748B" : wheels.hex}
            strokeWidth="3.5"
          />
          {Array.from({ length: 6 }).map((_, i) => {
            const angle = i * 60;
            return (
              <line
                key={angle}
                x1={cx}
                y1="144"
                x2={cx + Math.cos((angle * Math.PI) / 180) * 26}
                y2={144 + Math.sin((angle * Math.PI) / 180) * 26}
                stroke={isScan ? "#64748B" : wheels.hex}
                strokeWidth="2.4"
              />
            );
          })}
          <circle
            cx={cx}
            cy="144"
            r="5"
            fill={isSelected("wheels") ? "#F8FAFC" : "#CBD5E1"}
          />
        </g>
      ))}

      {/* Chassis / Frame Accents */}
      <g onClick={(e) => onZoneClick("frame_accents", e)} className="cursor-pointer">
        <path
          d="M110,144 L148,96 L220,96 L264,118 L294,144"
          fill="none"
          stroke={isScan ? "#F8FAFC" : frame.hex}
          strokeWidth={isSelected("frame_accents") ? 7 : 5}
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <line x1="128" y1="74" x2="106" y2="144" stroke="#8A909E" strokeWidth="4.5" />
      </g>

      {/* Engine Core */}
      <path
        d="M158,108 L224,108 L236,144 L170,148 Z"
        fill="#14171D"
        stroke="#232833"
        strokeWidth="1.5"
      />

      {/* Seat & Tail */}
      <path
        d="M214,88 L272,82 L318,68 L302,88 L238,100 Z"
        fill="#0F172A"
        stroke="#232833"
        strokeWidth="1.2"
      />

      {/* Fenders */}
      <g onClick={(e) => onZoneClick("fenders", e)} className="cursor-pointer">
        <path
          d="M72,118 Q102,94 134,112 L124,118 Q100,104 82,122 Z"
          fill={fenders.finish === "carbon" ? "url(#bikeCarbonWeave)" : fenders.hex}
          stroke={strokeFor("fenders")}
          strokeWidth={isSelected("fenders") ? 2 : 1}
        />
        <path
          d="M262,112 Q296,94 328,116 L318,122 Q294,106 270,118 Z"
          fill={fenders.finish === "carbon" ? "url(#bikeCarbonWeave)" : fenders.hex}
          stroke={strokeFor("fenders")}
          strokeWidth={isSelected("fenders") ? 2 : 1}
        />
      </g>

      {/* Fuel Tank */}
      <g onClick={(e) => onZoneClick("fuel_tank", e)} className="cursor-pointer">
        <path
          d="M148,86 Q172,58 214,66 Q230,72 232,90 L196,102 L152,98 Z"
          fill={tank.finish === "carbon" ? "url(#bikeCarbonWeave)" : tank.hex}
          stroke={strokeFor("fuel_tank")}
          strokeWidth={isSelected("fuel_tank") ? 2.2 : 1.2}
          strokeDasharray={isScan ? "4 3" : undefined}
        />
        {isScan && (
          <path
            d="M148,86 Q172,58 214,66 Q230,72 232,90 L196,102 L152,98 Z"
            fill="url(#bikeScanGrid)"
            className="pointer-events-none"
          />
        )}
      </g>

      {/* Front Fairing */}
      <g onClick={(e) => onZoneClick("front_fairing", e)} className="cursor-pointer">
        <path
          d="M104,76 L138,68 L156,94 L124,116 L98,94 Z"
          fill={fairing.finish === "carbon" ? "url(#bikeCarbonWeave)" : fairing.hex}
          stroke={strokeFor("front_fairing")}
          strokeWidth={isSelected("front_fairing") ? 2.2 : 1.2}
        />
        <polygon points="98,92 108,84 110,98" fill="#E0F2FE" fillOpacity="0.92" />
      </g>

      {/* Equipped Part: Smoked Visor */}
      {activeParts.visor && (
        <g
          transform={
            highlightSlot === "visor" && isScan ? `translate(${tx}, ${ty})` : undefined
          }
          className="pointer-events-none"
        >
          <path
            d="M118,68 Q128,46 144,50 L140,70 Z"
            fill={highlightSlot === "visor" ? "#F8FAFC" : "#0F172A"}
            fillOpacity="0.82"
            stroke="#8A909E"
            strokeWidth="1.2"
          />
        </g>
      )}

      {/* Equipped Part: Bar-End Mirrors */}
      {activeParts.mirrors && (
        <g
          transform={
            highlightSlot === "mirrors" && isScan ? `translate(${tx}, ${ty})` : undefined
          }
          className="pointer-events-none"
        >
          <line x1="138" y1="68" x2="148" y2="52" stroke="#8A909E" strokeWidth="2.5" />
          <circle
            cx="150"
            cy="49"
            r="6"
            fill="#14171D"
            stroke={highlightSlot === "mirrors" ? "#F8FAFC" : "#CBD5E1"}
            strokeWidth="1.8"
          />
        </g>
      )}

      {/* Equipped Part: Carbon Tip Slip-On Exhaust */}
      {activeParts.exhaust && (
        <g
          transform={
            highlightSlot === "exhaust" && isScan ? `translate(${tx}, ${ty})` : undefined
          }
          className="pointer-events-none"
        >
          <g
            transform={`translate(274, 132) scale(${
              highlightSlot === "exhaust" && isScan ? tScale : 1
            }) translate(-274, -132)`}
          >
            <path
              d="M226,144 L268,144 L318,120 L324,132 L272,154 L226,152 Z"
              fill={highlightSlot === "exhaust" ? "#F8FAFC" : "#334155"}
              stroke="#8A909E"
              strokeWidth="1"
            />
            <polygon points="316,121 326,118 331,129 322,133" fill="#0F172A" />
          </g>
        </g>
      )}
    </svg>
  );
}
