"use client";

import React, { useMemo } from "react";
import { FileJson, Image as ImageIcon } from "lucide-react";
import { toast } from "sonner";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";
import type {
  AnchorOverride,
  CustomizerVehicle,
  ZonePaint,
} from "@/types/studio";
import {
  BODY_STYLE_LABELS,
  getPartById,
  getPrimaryZoneKey,
  getSlotLabel,
  getZoneLabel,
} from "@/lib/mock-data";
import { AndroidBridgeClient, hasNativeAndroidBridge } from "@/lib/android-bridge";

interface ExportModalProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  vehicle: CustomizerVehicle;
  zonePaints: Record<string, ZonePaint>;
  activeParts: Record<string, string>;
  activeKitId: string | null;
  anchorOverrides: Record<string, AnchorOverride>;
}

export function ExportModal({
  open,
  onOpenChange,
  vehicle,
  zonePaints,
  activeParts,
  activeKitId,
  anchorOverrides,
}: ExportModalProps) {
  const primaryZone = getPrimaryZoneKey(vehicle);
  const primaryPaint: ZonePaint = zonePaints[primaryZone] ?? {
    hex: "#F8FAFC",
    finish: "gloss",
  };

  const equippedEntries = useMemo(
    () =>
      Object.entries(activeParts)
        .filter(([, id]) => Boolean(id))
        .map(([slot, id]) => ({
          slot,
          part: getPartById(id),
        })),
    [activeParts]
  );

  const buildExportJson = () => {
    const payload = {
      vehicle_id: vehicle.id,
      vehicle_name: vehicle.display_name,
      source_type: vehicle.source_type,
      vehicle_type: vehicle.vehicle_type,
      body_style: vehicle.body_style,
      primary_swatch: primaryPaint.hex,
      primary_finish: primaryPaint.finish,
      active_kit_id: activeKitId,
      zone_paints: zonePaints,
      active_parts: activeParts,
      ...(vehicle.source_type === "scan" && Object.keys(anchorOverrides).length > 0
        ? { anchor_overrides: anchorOverrides }
        : {}),
      exported_at: new Date().toISOString(),
    };
    return JSON.stringify(payload, null, 2);
  };

  const triggerBrowserDownload = (href: string, filename: string) => {
    const link = document.createElement("a");
    link.href = href;
    link.download = filename;
    document.body.appendChild(link);
    link.click();
    link.remove();
  };

  const handleExportJson = () => {
    const json = buildExportJson();
    AndroidBridgeClient.onRequestExport("json", json);
    if (!hasNativeAndroidBridge()) {
      const blob = new Blob([json], { type: "application/json" });
      const url = URL.createObjectURL(blob);
      triggerBrowserDownload(url, `${vehicle.model_tag}-build.json`);
      URL.revokeObjectURL(url);
    }
    toast.success("Build JSON exported", {
      description: `${vehicle.display_name} spec ready to share.`,
    });
  };

  const handleExportPng = () => {
    const canvas = document.createElement("canvas");
    canvas.width = 1080;
    canvas.height = 1350;
    const ctx = canvas.getContext("2d");
    if (!ctx) return;

    // Dark Studio background
    ctx.fillStyle = "#07080A";
    ctx.fillRect(0, 0, canvas.width, canvas.height);

    // Subtle radial spotlight tinted with primary swatch
    const glow = ctx.createRadialGradient(540, 420, 40, 540, 420, 520);
    glow.addColorStop(0, `${primaryPaint.hex}44`);
    glow.addColorStop(1, "rgba(11,13,16,0)");
    ctx.fillStyle = glow;
    ctx.fillRect(0, 0, 1080, 900);

    // Card frame
    ctx.strokeStyle = "rgba(255,255,255,0.09)";
    ctx.lineWidth = 3;
    ctx.beginPath();
    ctx.roundRect(48, 48, 984, 1254, 36);
    ctx.stroke();

    // Header tag
    ctx.fillStyle = "#919093";
    ctx.font = "600 24px monospace";
    ctx.fillText(
      `CAROO  ·  ${vehicle.source_type === "scan" ? "360° SCAN" : "STOCK"}`,
      96,
      128
    );

    // Vehicle Title
    ctx.fillStyle = "#F8FAFC";
    ctx.font = "700 62px sans-serif";
    ctx.fillText(vehicle.display_name, 96, 214);

    // Model tag
    ctx.fillStyle = "#F8FAFC";
    ctx.font = "600 28px monospace";
    ctx.fillText(vehicle.model_tag.toUpperCase(), 96, 266);

    // Large Swatch showcase card
    ctx.fillStyle = "#0F1115";
    ctx.strokeStyle = "#1F2229";
    ctx.beginPath();
    ctx.roundRect(96, 330, 888, 360, 28);
    ctx.fill();
    ctx.stroke();

    ctx.fillStyle = primaryPaint.hex;
    ctx.beginPath();
    ctx.roundRect(140, 380, 260, 260, 24);
    ctx.fill();
    ctx.strokeStyle = "rgba(255,255,255,0.22)";
    ctx.lineWidth = 3;
    ctx.stroke();

    ctx.fillStyle = "#919093";
    ctx.font = "500 24px monospace";
    ctx.fillText("PRIMARY PAINT", 448, 444);

    ctx.fillStyle = "#F8FAFC";
    ctx.font = "700 68px monospace";
    ctx.fillText(primaryPaint.hex.toUpperCase(), 448, 526);

    ctx.fillStyle = "#F8FAFC";
    ctx.font = "600 32px monospace";
    ctx.fillText(`FINISH: ${primaryPaint.finish.toUpperCase()}`, 448, 594);

    // Equipped Parts list
    ctx.fillStyle = "#919093";
    ctx.font = "500 24px monospace";
    ctx.fillText("EQUIPPED PARTS", 96, 774);

    if (equippedEntries.length === 0) {
      ctx.fillStyle = "#F8FAFC";
      ctx.font = "500 30px sans-serif";
      ctx.fillText("OEM Stock Specification", 96, 834);
    } else {
      equippedEntries.slice(0, 6).forEach(({ slot, part }, idx) => {
        const y = 834 + idx * 62;
        ctx.fillStyle = "#F8FAFC";
        ctx.font = "600 30px sans-serif";
        ctx.fillText(`${getSlotLabel(slot)}: ${part?.display_name ?? "Custom"}`, 96, y);
      });
    }

    // Footer
    ctx.fillStyle = "#77777A";
    ctx.font = "500 22px monospace";
    ctx.fillText(
      `EXPORTED ${new Date().toISOString().slice(0, 10)}`,
      96,
      1242
    );

    const dataUrl = canvas.toDataURL("image/png");
    AndroidBridgeClient.onRequestExport("png", dataUrl);
    if (!hasNativeAndroidBridge()) {
      triggerBrowserDownload(dataUrl, `${vehicle.model_tag}-spec-card.png`);
    }
    toast.success("Spec card PNG exported", {
      description: "Ready for sharing via Android Share Sheet.",
    });
  };

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Export & Share Build</DialogTitle>
          <DialogDescription>
            Preview your spec card and export as PNG or JSON payload.
          </DialogDescription>
        </DialogHeader>

        {/* Dark Studio Preview Card */}
        <div className="mt-3 overflow-hidden rounded-[8px] border border-[#1F2229] bg-[#07080A] p-4">
          <div className="flex items-start justify-between gap-2">
            <div className="min-w-0">
              <div className="font-mono-tech text-[10px] uppercase tracking-wider text-[#919093]">
                {BODY_STYLE_LABELS[vehicle.body_style] ?? vehicle.body_style} ·{" "}
                {vehicle.source_type === "scan" ? "360° SCAN" : "STOCK"}
              </div>
              <h3 className="font-display mt-0.5 truncate text-base font-semibold text-[#F8FAFC]">
                {vehicle.display_name}
              </h3>
            </div>
            <span className="font-mono-tech shrink-0 rounded-[4px] border border-[#1F2229] bg-[#0F1115] px-2 py-0.5 text-[10px] uppercase text-[#F8FAFC]">
              {vehicle.model_tag}
            </span>
          </div>

          {/* Primary Swatch Bar */}
          <div className="mt-3 flex items-center gap-3 rounded-[6px] border border-[#1F2229] bg-[#0F1115] p-3">
            <div
              className="h-12 w-12 shrink-0 rounded-[6px] border border-white/20 shadow-inner"
              style={{ backgroundColor: primaryPaint.hex }}
            />
            <div className="min-w-0 flex-1">
              <div className="font-mono-tech text-sm font-semibold text-[#F8FAFC]">
                {primaryPaint.hex.toUpperCase()}
              </div>
              <div className="font-mono-tech text-[10px] uppercase text-[#919093]">
                Finish: {primaryPaint.finish}
              </div>
            </div>
          </div>

          {/* Zone Breakdown (Stock) */}
          {vehicle.source_type === "stock" && (
            <div className="mt-3 flex flex-wrap gap-1.5">
              {Object.entries(zonePaints).map(([zone, p]) => (
                <span
                  key={zone}
                  className="font-mono-tech inline-flex items-center gap-1 rounded-[4px] border border-[#1F2229] bg-[#0F1115] px-2 py-0.5 text-[10px] text-[#919093]"
                >
                  <span
                    className="h-2 w-2 rounded-full border border-white/25"
                    style={{ backgroundColor: p.hex }}
                  />
                  {getZoneLabel(zone)}
                </span>
              ))}
            </div>
          )}

          {/* Equipped Parts Summary */}
          <div className="mt-3 border-t border-[#1F2229] pt-2.5">
            <div className="font-mono-tech mb-1.5 text-[10px] uppercase tracking-wider text-[#919093]">
              Equipped Parts ({equippedEntries.length})
            </div>
            {equippedEntries.length === 0 ? (
              <div className="text-xs text-[#919093]">OEM Factory Setup</div>
            ) : (
              <div className="space-y-1">
                {equippedEntries.map(({ slot, part }) => (
                  <div
                    key={slot}
                    className="flex items-center justify-between text-xs"
                  >
                    <span className="text-[#919093]">{getSlotLabel(slot)}</span>
                    <span className="font-medium text-[#F8FAFC]">
                      {part?.display_name ?? slot}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* Export Actions */}
        <div className="mt-3 grid grid-cols-2 gap-2">
          <Button variant="primary" onClick={handleExportPng} className="w-full">
            <ImageIcon className="h-4 w-4" strokeWidth={1.5} />
            Export PNG
          </Button>
          <Button variant="surface" onClick={handleExportJson} className="w-full">
            <FileJson className="h-4 w-4" strokeWidth={1.5} />
            Export JSON
          </Button>
        </div>

      </DialogContent>
    </Dialog>
  );
}
