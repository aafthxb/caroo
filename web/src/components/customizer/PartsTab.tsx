"use client";

import React, { useMemo, useState } from "react";
import { AnimatePresence, motion } from "framer-motion";
import { Check, ChevronDown, RotateCcw } from "lucide-react";
import { cn } from "@/lib/utils";
import { Slider } from "@/components/ui/slider";
import type { AnchorOverride, CustomizerVehicle } from "@/types/studio";
import { getCompatibleSlots, getPartsForSlot, getSlotLabel } from "@/lib/mock-data";
import { SlotIcon } from "./SlotIcon";

interface PartsTabProps {
  vehicle: CustomizerVehicle;
  activeParts: Record<string, string>;
  anchorOverrides: Record<string, AnchorOverride>;
  activeSlot: string;
  onSelectSlot: (slot: string) => void;
  onEquipPart: (slot: string, partId: string | null) => void;
  onChangeAnchorOverride: (slot: string, next: AnchorOverride) => void;
}

const DEFAULT_OVERRIDE: AnchorOverride = { x: 0, y: 0, z: 0, scale: 1 };

export function PartsTab({
  vehicle,
  activeParts,
  anchorOverrides,
  activeSlot,
  onSelectSlot,
  onEquipPart,
  onChangeAnchorOverride,
}: PartsTabProps) {
  const isScan = vehicle.source_type === "scan";
  const slots = useMemo(() => getCompatibleSlots(vehicle), [vehicle]);
  const effectiveSlot = slots.includes(activeSlot) ? activeSlot : (slots[0] ?? "");
  const slotParts = useMemo(
    () => (effectiveSlot ? getPartsForSlot(vehicle, effectiveSlot) : []),
    [vehicle, effectiveSlot]
  );

  const [isFineTuneOpen, setIsFineTuneOpen] = useState(isScan);
  const equippedPartId = activeParts[effectiveSlot] ?? null;
  const currentOverride = anchorOverrides[effectiveSlot] ?? DEFAULT_OVERRIDE;

  if (slots.length === 0) {
    return (
      <p className="py-6 text-center text-xs text-[#919093]">
        No compatible parts for this body style yet.
      </p>
    );
  }

  return (
    <div className="space-y-4 pb-2">
      {/* Slot pills */}
      <div className="no-scrollbar flex items-center gap-1.5 overflow-x-auto">
        {slots.map((slot) => {
          const active = effectiveSlot === slot;
          return (
            <motion.button
              key={slot}
              type="button"
              whileTap={{ scale: 0.96 }}
              onClick={() => onSelectSlot(slot)}
              className={cn(
                "flex shrink-0 items-center gap-1.5 rounded-[6px] border px-3 py-1.5 text-xs transition-colors",
                active
                  ? "border-[#F8FAFC] bg-[#F8FAFC] font-semibold text-[#07080A]"
                  : "border-[#1F2229] bg-[#171A20] font-medium text-[#919093] hover:border-[#2D3133] hover:text-[#F8FAFC]"
              )}
            >
              {getSlotLabel(slot)}
              {activeParts[slot] && (
                <span
                  className={cn(
                    "h-1.5 w-1.5 rounded-full",
                    active ? "bg-[#07080A]" : "bg-[#10B981]"
                  )}
                />
              )}
            </motion.button>
          );
        })}
      </div>

      {/* Part cards */}
      <div className="no-scrollbar -mx-4 flex snap-x gap-2.5 overflow-x-auto px-4">
        <motion.button
          type="button"
          whileTap={{ scale: 0.96 }}
          onClick={() => onEquipPart(effectiveSlot, null)}
          className={cn(
            "flex w-[142px] shrink-0 snap-start flex-col justify-between rounded-[8px] border p-3 text-left transition-colors",
            !equippedPartId
              ? "border-[#F8FAFC] bg-[#171A20]"
              : "border-[#1F2229] bg-[#0F1115] hover:border-[#2D3133]"
          )}
        >
          <SlotIcon slot={effectiveSlot} className="text-[#77777A]" />
          <div className="mt-4">
            <div className="text-xs font-medium text-[#F8FAFC]">Factory</div>
            <div className="font-mono-tech mt-0.5 text-[9px] uppercase text-[#77777A]">OEM default</div>
          </div>
        </motion.button>

        {slotParts.map((part) => {
          const isEquipped = equippedPartId === part.id;
          const exact = part.compatible_model_tags.includes(vehicle.model_tag);
          return (
            <motion.button
              key={part.id}
              type="button"
              whileTap={{ scale: 0.96 }}
              onClick={() => onEquipPart(effectiveSlot, part.id)}
              className={cn(
                "flex w-[168px] shrink-0 snap-start flex-col justify-between rounded-[8px] border p-3 text-left transition-colors",
                isEquipped
                  ? "border-[#F8FAFC] bg-[#171A20]"
                  : "border-[#1F2229] bg-[#0F1115] hover:border-[#2D3133]"
              )}
            >
              <div className="flex items-start justify-between">
                <SlotIcon slot={part.slot_type} className={isEquipped ? "text-[#F8FAFC]" : "text-[#919093]"} />
                {isEquipped && <Check className="h-4 w-4 text-[#F8FAFC]" strokeWidth={2} />}
              </div>
              <div className="mt-3">
                <div className="line-clamp-2 min-h-[32px] text-xs font-medium leading-4 text-[#F8FAFC]">
                  {part.display_name}
                </div>
                <div className="font-mono-tech mt-1.5 flex items-center gap-1.5 text-[9px] uppercase text-[#77777A]">
                  <span className="h-1.5 w-1.5 rounded-full bg-[#10B981]" />
                  {exact ? "Exact fit" : "Compatible"}
                </div>
              </div>
            </motion.button>
          );
        })}
      </div>

      {/* Fine-Tune Position (scan only) */}
      {isScan && equippedPartId && (
        <div className="border-t border-[#1F2229] pt-1">
          <button
            type="button"
            onClick={() => setIsFineTuneOpen((prev) => !prev)}
            className="flex w-full items-center justify-between py-2.5 text-left"
          >
            <span className="text-[13px] font-medium text-[#F8FAFC]">Fine-Tune Position</span>
            <ChevronDown
              className={cn("h-4 w-4 text-[#919093] transition-transform", isFineTuneOpen && "rotate-180")}
              strokeWidth={1.5}
            />
          </button>

          <AnimatePresence initial={false}>
            {isFineTuneOpen && (
              <motion.div
                initial={{ height: 0, opacity: 0 }}
                animate={{ height: "auto", opacity: 1 }}
                exit={{ height: 0, opacity: 0 }}
                transition={{ duration: 0.2 }}
                className="overflow-hidden"
              >
                <div className="space-y-2 pb-1">
                  {(
                    [
                      { key: "x", label: "X", min: -0.3, max: 0.3, step: 0.01 },
                      { key: "y", label: "Y", min: -0.3, max: 0.3, step: 0.01 },
                      { key: "z", label: "Z", min: -0.3, max: 0.3, step: 0.01 },
                      { key: "scale", label: "Scale", min: 0.8, max: 1.25, step: 0.01 },
                    ] as const
                  ).map((axis) => (
                    <div key={axis.key} className="flex items-center gap-3">
                      <span className="font-mono-tech w-9 text-[10px] uppercase text-[#77777A]">{axis.label}</span>
                      <Slider
                        min={axis.min}
                        max={axis.max}
                        step={axis.step}
                        value={[currentOverride[axis.key]]}
                        onValueChange={([val]) =>
                          onChangeAnchorOverride(effectiveSlot, {
                            ...currentOverride,
                            [axis.key]: Number(val.toFixed(2)),
                          })
                        }
                      />
                      <span className="font-mono-tech w-12 text-right text-[11px] text-[#919093]">
                        {axis.key === "scale"
                          ? `${currentOverride.scale.toFixed(2)}×`
                          : `${currentOverride[axis.key] >= 0 ? "+" : ""}${currentOverride[axis.key].toFixed(2)}`}
                      </span>
                    </div>
                  ))}

                  <motion.button
                    type="button"
                    whileTap={{ scale: 0.96 }}
                    onClick={() => onChangeAnchorOverride(effectiveSlot, { ...DEFAULT_OVERRIDE })}
                    className="font-mono-tech flex items-center gap-1.5 pt-1 text-[10px] uppercase text-[#919093] hover:text-[#F8FAFC]"
                  >
                    <RotateCcw className="h-3 w-3" strokeWidth={1.5} />
                    Reset anchor
                  </motion.button>
                </div>
              </motion.div>
            )}
          </AnimatePresence>
        </div>
      )}
    </div>
  );
}
