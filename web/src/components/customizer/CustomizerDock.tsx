"use client";

import React from "react";
import { Drawer } from "vaul";
import { AnimatePresence, motion } from "framer-motion";
import { cn } from "@/lib/utils";
import type {
  AnchorOverride,
  CustomizerVehicle,
  KitPreset,
  ZonePaint,
} from "@/types/studio";
import type { AiStylePreset } from "@/lib/mock-data";
import { PaintTab } from "./PaintTab";
import { PartsTab } from "./PartsTab";
import { KitsTab } from "./KitsTab";
import { AiStyleTab } from "./AiStyleTab";

export type DockTabId = "paint" | "parts" | "kits" | "ai";

const SNAP_POINTS: Array<number | string> = [0.2, 0.38, 0.75];

const DOCK_TABS: Array<{ id: DockTabId; label: string }> = [
  { id: "paint", label: "PAINT" },
  { id: "parts", label: "PARTS" },
  { id: "kits", label: "KITS" },
  { id: "ai", label: "AI" },
];

interface CustomizerDockProps {
  vehicle: CustomizerVehicle;
  activeTab: DockTabId;
  onTabChange: (tab: DockTabId) => void;
  snapPoint: number | string | null;
  onSnapChange: (snap: number | string | null) => void;
  zonePaints: Record<string, ZonePaint>;
  selectedZone: string;
  onSelectZone: (zone: string) => void;
  onChangePaint: (zone: string, patch: Partial<ZonePaint>) => void;
  activeParts: Record<string, string>;
  anchorOverrides: Record<string, AnchorOverride>;
  activeSlot: string;
  onSelectSlot: (slot: string) => void;
  onEquipPart: (slot: string, partId: string | null) => void;
  onChangeAnchorOverride: (slot: string, next: AnchorOverride) => void;
  activeKitId: string | null;
  onApplyKit: (kit: KitPreset) => void;
  aiChips: AiStylePreset[];
  onApplyAiPreset: (preset: AiStylePreset) => void;
  onSubmitAiPrompt: (prompt: string) => void;
}

export function CustomizerDock({
  vehicle,
  activeTab,
  onTabChange,
  snapPoint,
  onSnapChange,
  zonePaints,
  selectedZone,
  onSelectZone,
  onChangePaint,
  activeParts,
  anchorOverrides,
  activeSlot,
  onSelectSlot,
  onEquipPart,
  onChangeAnchorOverride,
  activeKitId,
  onApplyKit,
  aiChips,
  onApplyAiPreset,
  onSubmitAiPrompt,
}: CustomizerDockProps) {
  const handleSelectTab = (tab: DockTabId) => {
    onTabChange(tab);
    if (typeof snapPoint === "number" && snapPoint <= 0.21) {
      onSnapChange(0.38);
    }
  };

  return (
    <Drawer.Root
      open={true}
      modal={false}
      dismissible={false}
      snapPoints={SNAP_POINTS}
      activeSnapPoint={snapPoint}
      setActiveSnapPoint={onSnapChange}
      shouldScaleBackground={false}
    >
      <Drawer.Portal>
        <Drawer.Content
          aria-label="Vehicle Customizer Controls"
          className="fixed bottom-0 left-0 right-0 z-30 mx-auto flex h-dvh max-w-[480px] flex-col rounded-t-[8px] border-t border-[#1F2229] bg-[#0B0D11] text-[#F8FAFC] shadow-[0_-16px_40px_rgba(0,0,0,0.65)]"
        >
          <Drawer.Title className="sr-only">
            Vehicle Customization Dock
          </Drawer.Title>

          {/* Drag handle */}
          <div className="flex shrink-0 cursor-grab justify-center pb-2 pt-2.5 active:cursor-grabbing">
            <div className="h-[3px] w-9 rounded-full bg-[#2D3133]" />
          </div>

          {/* Segmented tab bar with 2px white layoutId underline */}
          <div className="shrink-0 px-4">
            <div className="grid grid-cols-4 border-b border-[#1F2229]">
              {DOCK_TABS.map((tab) => {
                const active = activeTab === tab.id;
                return (
                  <motion.button
                    key={tab.id}
                    type="button"
                    whileTap={{ scale: 0.96 }}
                    onClick={() => handleSelectTab(tab.id)}
                    className={cn(
                      "relative h-10 text-[11px] font-medium tracking-[0.16em] transition-colors",
                      active ? "text-[#F8FAFC]" : "text-[#77777A] hover:text-[#919093]"
                    )}
                  >
                    {tab.label}
                    {active && (
                      <motion.span
                        layoutId="customizer-tab"
                        transition={{ duration: 0.15, ease: "easeOut" }}
                        className="absolute inset-x-3 -bottom-px h-[2px] bg-[#F8FAFC]"
                      />
                    )}
                  </motion.button>
                );
              })}
            </div>
          </div>

          <div className="h-3 shrink-0" />

          {/* Active Tab Content */}
          <div
            className="no-scrollbar min-h-0 flex-1 overflow-y-auto px-4"
            style={{
              paddingBottom: "calc(var(--safe-area-bottom, 16px) + 28dvh)",
            }}
          >
            <AnimatePresence mode="wait">
              <motion.div
                key={activeTab}
                initial={{ opacity: 0, y: 6 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -4 }}
                transition={{ duration: 0.15, ease: "easeOut" }}
              >
                {activeTab === "paint" && (
                  <PaintTab
                    vehicle={vehicle}
                    zonePaints={zonePaints}
                    selectedZone={selectedZone}
                    onSelectZone={onSelectZone}
                    onChangePaint={onChangePaint}
                  />
                )}
                {activeTab === "parts" && (
                  <PartsTab
                    vehicle={vehicle}
                    activeParts={activeParts}
                    anchorOverrides={anchorOverrides}
                    activeSlot={activeSlot}
                    onSelectSlot={onSelectSlot}
                    onEquipPart={onEquipPart}
                    onChangeAnchorOverride={onChangeAnchorOverride}
                  />
                )}
                {activeTab === "kits" && (
                  <KitsTab
                    vehicle={vehicle}
                    activeKitId={activeKitId}
                    onApplyKit={onApplyKit}
                  />
                )}
                {activeTab === "ai" && (
                  <AiStyleTab
                    chips={aiChips}
                    onApplyPreset={onApplyAiPreset}
                    onSubmitPrompt={onSubmitAiPrompt}
                  />
                )}
              </motion.div>
            </AnimatePresence>
          </div>
        </Drawer.Content>
      </Drawer.Portal>
    </Drawer.Root>
  );
}
