"use client";

import React, { useState } from "react";
import { motion } from "framer-motion";
import { ArrowUp } from "lucide-react";
import type { AiStylePreset } from "@/lib/mock-data";

interface AiStyleTabProps {
  chips: AiStylePreset[];
  onApplyPreset: (preset: AiStylePreset) => void;
  onSubmitPrompt: (prompt: string) => void;
}

export function AiStyleTab({ chips, onApplyPreset, onSubmitPrompt }: AiStyleTabProps) {
  const [prompt, setPrompt] = useState("");

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = prompt.trim();
    if (!trimmed) return;
    onSubmitPrompt(trimmed);
    setPrompt("");
  };

  return (
    <div className="space-y-4 pb-2">
      <form onSubmit={handleSubmit} className="flex items-center gap-2">
        <input
          type="text"
          value={prompt}
          onChange={(e) => setPrompt(e.target.value)}
          placeholder="Describe a color, finish, or mood"
          className="h-10 w-full rounded-[6px] border border-[#1F2229] bg-[#0F1115] px-3 text-xs text-[#F8FAFC] placeholder:text-[#77777A] focus:border-[#F8FAFC] focus:outline-none"
        />
        <motion.button
          type="submit"
          whileTap={{ scale: 0.96 }}
          aria-label="Apply style prompt"
          className="flex h-10 w-10 shrink-0 items-center justify-center rounded-[6px] bg-[#F8FAFC] text-[#07080A]"
        >
          <ArrowUp className="h-4 w-4" strokeWidth={2} />
        </motion.button>
      </form>

      <div className="divide-y divide-[#1F2229] border-y border-[#1F2229]">
        {chips.map((chip) => (
          <motion.button
            key={chip.id}
            type="button"
            whileTap={{ scale: 0.96 }}
            onClick={() => onApplyPreset(chip)}
            className="flex w-full items-center justify-between gap-3 py-2.5 text-left transition-colors hover:bg-[#171A20]/60"
          >
            <div className="flex min-w-0 items-center gap-3">
              <span className="h-5 w-5 shrink-0 rounded-full border border-white/20" style={{ backgroundColor: chip.hex }} />
              <div className="min-w-0">
                <div className="text-[13px] font-medium text-[#F8FAFC]">{chip.label}</div>
                <div className="truncate text-[11px] text-[#919093]">{chip.prompt}</div>
              </div>
            </div>
            <span className="font-mono-tech shrink-0 text-[9px] uppercase text-[#77777A]">{chip.finish}</span>
          </motion.button>
        ))}
      </div>
    </div>
  );
}
