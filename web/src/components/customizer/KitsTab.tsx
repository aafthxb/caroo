"use client";

import React, { useMemo } from "react";
import { motion } from "framer-motion";
import { Check } from "lucide-react";
import { cn } from "@/lib/utils";
import type { CustomizerVehicle, KitPreset } from "@/types/studio";
import { getKitsForVehicle } from "@/lib/mock-data";
import { finishDiscStyle } from "./PaintTab";

interface KitsTabProps {
  vehicle: CustomizerVehicle;
  activeKitId: string | null;
  onApplyKit: (kit: KitPreset) => void;
}

export function KitsTab({ vehicle, activeKitId, onApplyKit }: KitsTabProps) {
  const kits = useMemo(() => getKitsForVehicle(vehicle), [vehicle]);

  return (
    <div className="space-y-3 pb-2">
      <div className="no-scrollbar -mx-4 flex snap-x snap-mandatory gap-2.5 overflow-x-auto px-4">
        {kits.map((kit) => {
          const isActive = activeKitId === kit.id;
          const paints = Object.values(kit.zone_paints);
          const partCount = Object.keys(kit.active_parts).length;
          const fits = kit.compatible_body_styles.includes(vehicle.body_style);

          return (
            <motion.button
              key={kit.id}
              type="button"
              whileTap={{ scale: 0.96 }}
              onClick={() => onApplyKit(kit)}
              className={cn(
                "flex w-[260px] shrink-0 snap-start flex-col justify-between rounded-[8px] border p-3.5 text-left transition-colors",
                isActive
                  ? "border-[#F8FAFC] bg-[#171A20]"
                  : "border-[#1F2229] bg-[#0F1115] hover:border-[#2D3133]"
              )}
            >
              <div className="flex items-start justify-between gap-2">
                <h3 className="font-display text-[15px] font-semibold text-[#F8FAFC]">{kit.display_name}</h3>
                {isActive && <Check className="h-4 w-4 shrink-0 text-[#F8FAFC]" strokeWidth={2} />}
              </div>
              <p className="mt-1.5 line-clamp-2 text-[11px] leading-4 text-[#919093]">{kit.summary}</p>

              <div className="mt-4 flex items-center justify-between">
                <div className="flex items-center -space-x-1.5">
                  {paints.map((p, i) => (
                    <span
                      key={`${kit.id}-${i}`}
                      className="h-5 w-5 rounded-full border border-[#0B0D11]"
                      style={finishDiscStyle(p.hex, p.finish)}
                      title={`${p.hex} ${p.finish}`}
                    />
                  ))}
                </div>
                <span className="font-mono-tech flex items-center gap-1.5 text-[9px] uppercase text-[#77777A]">
                  <span className={cn("h-1.5 w-1.5 rounded-full", fits ? "bg-[#10B981]" : "bg-[#F59E0B]")} />
                  {partCount} parts · {fits ? "fits" : "adapted"}
                </span>
              </div>
            </motion.button>
          );
        })}
      </div>
    </div>
  );
}
