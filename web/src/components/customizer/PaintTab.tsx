"use client";

import React, { useEffect, useState } from "react";
import { motion } from "framer-motion";
import { cn } from "@/lib/utils";
import type { CustomizerVehicle, PaintFinish, ZonePaint } from "@/types/studio";
import {
  CURATED_SWATCHES,
  getAvailableFinishes,
  getPrimaryZoneKey,
  getZoneLabel,
} from "@/lib/mock-data";

interface PaintTabProps {
  vehicle: CustomizerVehicle;
  zonePaints: Record<string, ZonePaint>;
  selectedZone: string;
  onSelectZone: (zone: string) => void;
  onChangePaint: (zone: string, patch: Partial<ZonePaint>) => void;
}

const FINISH_LABELS: Record<PaintFinish, string> = {
  gloss: "Gloss",
  matte: "Matte",
  metallic: "Metallic",
  carbon: "Carbon",
};

/** Tactile finish disc with realistic specular shading per finish. */
export function finishDiscStyle(hex: string, finish: PaintFinish): React.CSSProperties {
  switch (finish) {
    case "gloss":
      return {
        background: `radial-gradient(circle at 30% 24%, rgba(255,255,255,0.9) 0, rgba(255,255,255,0) 26%), radial-gradient(circle at 72% 82%, rgba(0,0,0,0.5) 0, rgba(0,0,0,0) 58%), ${hex}`,
        boxShadow: "inset 0 -2px 4px rgba(0,0,0,0.35), inset 0 1px 1px rgba(255,255,255,0.35)",
      };
    case "metallic":
      return {
        background: `radial-gradient(circle at 28% 22%, rgba(255,255,255,0.75) 0, rgba(255,255,255,0) 22%), conic-gradient(from 200deg at 50% 50%, ${hex}, rgba(255,255,255,0.5), ${hex} 30%, rgba(0,0,0,0.55) 55%, ${hex} 75%, rgba(255,255,255,0.35), ${hex})`,
        boxShadow: "inset 0 -2px 4px rgba(0,0,0,0.4), inset 0 1px 1px rgba(255,255,255,0.3)",
      };
    case "carbon":
      return {
        background: `radial-gradient(circle at 30% 24%, rgba(255,255,255,0.28) 0, rgba(255,255,255,0) 30%), repeating-linear-gradient(45deg, #14171D 0 2px, #232833 2px 4px), repeating-linear-gradient(-45deg, rgba(255,255,255,0.05) 0 2px, transparent 2px 4px), #101319`,
        boxShadow: "inset 0 -2px 4px rgba(0,0,0,0.5), inset 0 1px 1px rgba(255,255,255,0.15)",
      };
    case "matte":
    default:
      return {
        background: `radial-gradient(circle at 50% 40%, rgba(255,255,255,0.06), rgba(0,0,0,0.18) 100%), ${hex}`,
        boxShadow: "inset 0 -6px 10px rgba(0,0,0,0.28)",
      };
  }
}

export function PaintTab({
  vehicle,
  zonePaints,
  selectedZone,
  onSelectZone,
  onChangePaint,
}: PaintTabProps) {
  const isScan = vehicle.source_type === "scan";
  const activeZone = isScan ? "unified_body" : selectedZone;
  const fallbackZone = getPrimaryZoneKey(vehicle);
  const currentPaint: ZonePaint = zonePaints[activeZone] ??
    zonePaints[fallbackZone] ?? { hex: "#8A909E", finish: "gloss" };

  const finishes = getAvailableFinishes(vehicle.source_type);
  const [hexDraft, setHexDraft] = useState(currentPaint.hex.toUpperCase());

  useEffect(() => {
    setHexDraft(currentPaint.hex.toUpperCase());
  }, [currentPaint.hex, activeZone]);

  const handleHexInput = (raw: string) => {
    const cleaned = raw.startsWith("#") ? raw.toUpperCase() : `#${raw.toUpperCase()}`;
    setHexDraft(cleaned);
    if (/^#[0-9A-F]{6}$/.test(cleaned)) {
      onChangePaint(activeZone, { hex: cleaned });
    }
  };

  return (
    <div className="space-y-4 pb-2">
      {isScan ? (
        <div className="flex items-center justify-between border-b border-[#1F2229] pb-2.5">
          <div className="flex items-center gap-2.5">
            <span
              className="h-3.5 w-3.5 rounded-full border border-white/25"
              style={{ backgroundColor: currentPaint.hex }}
            />
            <span className="text-[13px] font-medium text-[#F8FAFC]">Unified Body Tint</span>
          </div>
          <span className="font-mono-tech text-[10px] uppercase text-[#77777A]">360° scan</span>
        </div>
      ) : (
        <div className="no-scrollbar flex items-center gap-1.5 overflow-x-auto">
          {vehicle.editable_zones.map((zone) => {
            const paint = zonePaints[zone] ?? { hex: "#8A909E", finish: "gloss" };
            const active = activeZone === zone;
            return (
              <motion.button
                key={zone}
                type="button"
                whileTap={{ scale: 0.96 }}
                onClick={() => onSelectZone(zone)}
                className={cn(
                  "flex shrink-0 items-center gap-2 rounded-[6px] border px-3 py-1.5 text-xs transition-colors",
                  active
                    ? "border-[#F8FAFC] bg-[#F8FAFC] font-semibold text-[#07080A]"
                    : "border-[#1F2229] bg-[#171A20] font-medium text-[#919093] hover:border-[#2D3133] hover:text-[#F8FAFC]"
                )}
              >
                <span
                  className={cn(
                    "h-2.5 w-2.5 rounded-full border",
                    active ? "border-[#07080A]/25" : "border-white/25"
                  )}
                  style={{ backgroundColor: paint.hex }}
                />
                {getZoneLabel(zone)}
              </motion.button>
            );
          })}
        </div>
      )}

      {/* Finish pills */}
      <div
        className={cn(
          "grid gap-1.5",
          finishes.length === 3 ? "grid-cols-3" : "grid-cols-4"
        )}
      >
        {finishes.map((finish) => {
          const active = currentPaint.finish === finish;
          return (
            <motion.button
              key={finish}
              type="button"
              whileTap={{ scale: 0.96 }}
              onClick={() => onChangePaint(activeZone, { finish })}
              className={cn(
                "rounded-[6px] border py-1.5 text-xs transition-colors",
                active
                  ? "border-[#F8FAFC] bg-[#F8FAFC] font-semibold text-[#07080A]"
                  : "border-[#1F2229] bg-[#171A20] font-medium text-[#919093] hover:border-[#2D3133] hover:text-[#F8FAFC]"
              )}
            >
              {FINISH_LABELS[finish]}
            </motion.button>
          );
        })}
      </div>

      {/* 16 curated finish discs */}
      <div className="grid grid-cols-8 gap-y-3">
        {CURATED_SWATCHES.map((swatch) => {
          const active = currentPaint.hex.toUpperCase() === swatch.hex.toUpperCase();
          return (
            <motion.button
              key={swatch.hex}
              type="button"
              whileTap={{ scale: 0.96 }}
              title={`${swatch.name} ${swatch.hex}`}
              aria-label={`${swatch.name} ${swatch.hex}`}
              aria-pressed={active}
              onClick={() => onChangePaint(activeZone, { hex: swatch.hex })}
              className="flex items-center justify-center"
            >
              <span
                className={cn(
                  "block h-9 w-9 rounded-full border border-white/15 transition-shadow",
                  active && "border-transparent ring-2 ring-[#F8FAFC] ring-offset-2 ring-offset-[#0B0D11]"
                )}
                style={finishDiscStyle(swatch.hex, currentPaint.finish)}
              />
            </motion.button>
          );
        })}
      </div>

      {/* Hex */}
      <div className="flex items-center justify-between border-t border-[#1F2229] pt-3">
        <span className="font-mono-tech text-[10px] uppercase text-[#77777A]">Custom hex</span>
        <div className="flex items-center gap-2">
          <input
            type="text"
            value={hexDraft}
            onChange={(e) => handleHexInput(e.target.value)}
            maxLength={7}
            spellCheck={false}
            aria-label="Custom paint hex value"
            className="font-mono-tech w-[84px] rounded-[6px] border border-[#1F2229] bg-[#0F1115] px-2 py-1 text-center text-xs uppercase text-[#F8FAFC] focus:border-[#F8FAFC] focus:outline-none"
          />
          <input
            type="color"
            value={/^#[0-9A-F]{6}$/i.test(currentPaint.hex) ? currentPaint.hex : "#8A909E"}
            onChange={(e) => onChangePaint(activeZone, { hex: e.target.value.toUpperCase() })}
            aria-label="Pick custom color"
            className="studio-color-input h-7 w-7 rounded-[6px]"
          />
        </div>
      </div>
    </div>
  );
}
