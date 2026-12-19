"use client";

import React, { useState } from "react";
import { AnimatePresence, motion } from "framer-motion";
import { ArrowUp, X } from "lucide-react";
import type { AiStylePreset } from "@/lib/mock-data";

interface AiStyleBarProps {
  open: boolean;
  chips: AiStylePreset[];
  bottomOffsetFraction: number;
  onApplyPreset: (preset: AiStylePreset) => void;
  onSubmitPrompt: (prompt: string) => void;
  onClose: () => void;
}

export function AiStyleBar({
  open,
  chips,
  bottomOffsetFraction,
  onApplyPreset,
  onSubmitPrompt,
  onClose,
}: AiStyleBarProps) {
  const [prompt, setPrompt] = useState("");

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = prompt.trim();
    if (!trimmed) return;
    onSubmitPrompt(trimmed);
    setPrompt("");
  };

  return (
    <AnimatePresence>
      {open && (
        <motion.div
          initial={{ opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          exit={{ opacity: 0, y: 8 }}
          transition={{ type: "spring", stiffness: 340, damping: 30 }}
          className="fixed left-3 right-3 z-40 mx-auto max-w-[420px] rounded-[8px] border border-[#1F2229] bg-[#0B0D11]/95 p-2.5 shadow-[0_16px_48px_rgba(0,0,0,0.7)] backdrop-blur-md"
          style={{
            bottom: `calc(${Math.round(Math.min(bottomOffsetFraction, 0.42) * 100)}dvh + 10px)`,
          }}
        >
          <div className="mb-2 flex items-center justify-between px-0.5">
            <span className="font-mono-tech text-[10px] uppercase text-[#919093]">AI style</span>
            <motion.button
              type="button"
              whileTap={{ scale: 0.96 }}
              onClick={onClose}
              aria-label="Close AI style bar"
              className="flex h-6 w-6 items-center justify-center rounded-[6px] text-[#919093] hover:text-[#F8FAFC]"
            >
              <X className="h-3.5 w-3.5" strokeWidth={1.5} />
            </motion.button>
          </div>

          <form onSubmit={handleSubmit} className="flex items-center gap-1.5">
            <input
              type="text"
              value={prompt}
              onChange={(e) => setPrompt(e.target.value)}
              placeholder="Matte stealth grey, red calipers"
              className="h-9 min-w-0 flex-1 rounded-[6px] border border-[#1F2229] bg-[#0F1115] px-3 text-xs text-[#F8FAFC] placeholder:text-[#77777A] focus:border-[#F8FAFC] focus:outline-none"
            />
            <motion.button
              type="submit"
              whileTap={{ scale: 0.96 }}
              aria-label="Apply style prompt"
              className="flex h-9 w-9 shrink-0 items-center justify-center rounded-[6px] bg-[#F8FAFC] text-[#07080A]"
            >
              <ArrowUp className="h-4 w-4" strokeWidth={2} />
            </motion.button>
          </form>

          <div className="no-scrollbar mt-2 flex items-center gap-1.5 overflow-x-auto">
            {chips.map((chip) => (
              <motion.button
                key={chip.id}
                type="button"
                whileTap={{ scale: 0.96 }}
                onClick={() => onApplyPreset(chip)}
                className="flex shrink-0 items-center gap-1.5 rounded-[6px] border border-[#1F2229] bg-[#171A20] px-2.5 py-1.5 text-[11px] font-medium text-[#F8FAFC] transition-colors hover:border-[#2D3133]"
              >
                <span className="h-2.5 w-2.5 rounded-full border border-white/25" style={{ backgroundColor: chip.hex }} />
                {chip.label}
              </motion.button>
            ))}
          </div>
        </motion.div>
      )}
    </AnimatePresence>
  );
}
