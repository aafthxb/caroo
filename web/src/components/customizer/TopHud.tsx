"use client";

import React from "react";
import { motion } from "framer-motion";
import { ChevronLeft, SlidersHorizontal, Upload } from "lucide-react";
import { cn } from "@/lib/utils";
import type { CustomizerVehicle } from "@/types/studio";

interface TopHudProps {
  vehicle: CustomizerVehicle;
  isDirty: boolean;
  isAiBarOpen: boolean;
  onBack: () => void;
  onToggleAiBar: () => void;
  onOpenExport: () => void;
  onSave: () => void;
}

const iconBtn =
  "flex h-8 w-8 items-center justify-center rounded-[6px] border border-[#1F2229] bg-[#0F1115]/90 text-[#919093] transition-colors hover:border-[#2D3133] hover:text-[#F8FAFC]";

export function TopHud({
  vehicle,
  isDirty,
  isAiBarOpen,
  onBack,
  onToggleAiBar,
  onOpenExport,
  onSave,
}: TopHudProps) {
  return (
    <header
      className="fixed inset-x-0 top-0 z-30 border-b border-[#1F2229] bg-[#0B0D11]/80 backdrop-blur-md"
      style={{ paddingTop: "calc(var(--safe-area-top, 16px) + 6px)" }}
    >
      <div className="flex items-center justify-between gap-2 px-3 pb-2.5">
        <div className="flex min-w-0 flex-1 items-center gap-2.5">
          <motion.button
            type="button"
            whileTap={{ scale: 0.96 }}
            onClick={onBack}
            aria-label="Go back"
            className="flex h-8 w-8 shrink-0 items-center justify-center rounded-[6px] border border-[#1F2229] bg-[#0F1115]/90 text-[#F8FAFC] transition-colors hover:border-[#2D3133]"
          >
            <ChevronLeft className="h-4 w-4" strokeWidth={1.5} />
          </motion.button>
          <div className="min-w-0 flex-1">
            <h1 className="font-display truncate text-[15px] font-semibold leading-tight text-[#F8FAFC]">
              {vehicle.display_name}
            </h1>
            <div className="mt-0.5 flex items-center gap-1.5">
              <span className="font-mono-tech inline-flex items-center rounded-[4px] border border-[#1F2229] bg-[#171A20] px-1.5 py-[1px] text-[9px] uppercase text-[#919093]">
                {vehicle.source_type === "scan" ? "360° SCAN" : "STOCK"}
              </span>
              {isDirty && (
                <span
                  className="h-1.5 w-1.5 rounded-full bg-[#F8FAFC]"
                  title="Unsaved changes"
                />
              )}
            </div>
          </div>
        </div>

        <div className="flex shrink-0 items-center gap-1.5">
          <motion.button
            type="button"
            whileTap={{ scale: 0.96 }}
            onClick={onToggleAiBar}
            aria-label="Toggle AI style"
            aria-pressed={isAiBarOpen}
            className={cn(
              "flex h-8 w-8 items-center justify-center rounded-[6px] border transition-colors",
              isAiBarOpen
                ? "border-[#F8FAFC] bg-[#F8FAFC] text-[#07080A]"
                : "border-[#1F2229] bg-[#0F1115]/90 text-[#919093] hover:border-[#2D3133] hover:text-[#F8FAFC]"
            )}
          >
            <SlidersHorizontal className="h-4 w-4" strokeWidth={1.5} />
          </motion.button>
          <motion.button
            type="button"
            whileTap={{ scale: 0.96 }}
            onClick={onOpenExport}
            aria-label="Export build"
            className={iconBtn}
          >
            <Upload className="h-4 w-4" strokeWidth={1.5} />
          </motion.button>
          <motion.button
            type="button"
            whileTap={{ scale: 0.96 }}
            onClick={onSave}
            className={cn(
              "h-8 rounded-[6px] border px-3 text-xs transition-colors",
              isDirty
                ? "border-[#F8FAFC] bg-[#F8FAFC] font-semibold text-[#07080A]"
                : "border-[#1F2229] bg-[#171A20] font-medium text-[#919093]"
            )}
          >
            Save
          </motion.button>
        </div>
      </div>
    </header>
  );
}
