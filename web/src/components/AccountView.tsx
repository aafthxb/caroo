"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import { motion } from "framer-motion";
import {
  ArrowLeft,
  ChevronRight,
  Contrast,
  Layers,
  LogOut,
  RefreshCw,
  Ruler,
  Smartphone,
} from "lucide-react";
import { toast } from "sonner";
import { cn } from "@/lib/utils";
import { mockGarage } from "@/lib/mock-data";
import {
  AndroidBridgeClient,
  getStudioInitPayload,
  hasNativeAndroidBridge,
} from "@/lib/android-bridge";

type StudioLighting = "obsidian" | "neutral";
type MeasurementUnits = "metric" | "imperial";

const TAP_TRANSITION = { duration: 0.12, ease: "easeOut" } as const;
const BACK_TRANSITION = { duration: 0.14, ease: [0.22, 1, 0.36, 1] } as const;
const STORAGE_LIGHTING_KEY = "caroo_pref_lighting";
const STORAGE_UNITS_KEY = "caroo_pref_units";
const MAX_GARAGE_SLOTS = 12;

export interface AccountViewProps {
  initials: string;
  previousTabLabel: string;
  onBack: () => void;
  onNavigateGarage: (subTab: "builds" | "scans") => void;
}

export function AccountView({
  initials,
  previousTabLabel,
  onBack,
  onNavigateGarage,
}: AccountViewProps) {
  const [lighting, setLighting] = useState<StudioLighting>("obsidian");
  const [units, setUnits] = useState<MeasurementUnits>("metric");
  const [isNativeBridge, setIsNativeBridge] = useState(false);
  const [appVersion, setAppVersion] = useState("0.1");
  const [checkingUpdates, setCheckingUpdates] = useState(false);

  const updateTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    setIsNativeBridge(hasNativeAndroidBridge());
    const init = getStudioInitPayload();
    if (init.appVersion) {
      setAppVersion(init.appVersion);
    }

    try {
      const savedLighting = window.localStorage.getItem(STORAGE_LIGHTING_KEY);
      if (savedLighting === "obsidian" || savedLighting === "neutral") {
        setLighting(savedLighting);
      }
      const savedUnits = window.localStorage.getItem(STORAGE_UNITS_KEY);
      if (savedUnits === "metric" || savedUnits === "imperial") {
        setUnits(savedUnits);
      }
    } catch {
      // Ignore storage access errors in restricted WebViews
    }

    return () => {
      if (updateTimerRef.current) {
        clearTimeout(updateTimerRef.current);
      }
    };
  }, []);

  const stats = useMemo(() => {
    const savedBuildsCount = mockGarage.saved_builds.length;
    const scansCount = mockGarage.my_scans.length;
    const coveredScanIds = new Set(
      mockGarage.saved_builds
        .filter((b) => b.source_type === "scan")
        .map((b) => b.vehicle_id)
    );
    const usedGarageSlots =
      savedBuildsCount +
      mockGarage.my_scans.filter(
        (s) => s.status === "completed" && !coveredScanIds.has(s.id)
      ).length;

    return { savedBuildsCount, scansCount, usedGarageSlots };
  }, []);

  const toggleLighting = () => {
    const next: StudioLighting = lighting === "obsidian" ? "neutral" : "obsidian";
    setLighting(next);
    try {
      window.localStorage.setItem(STORAGE_LIGHTING_KEY, next);
    } catch {
      // Ignore storage access errors
    }
  };

  const selectUnits = (next: MeasurementUnits) => {
    if (next === units) return;
    setUnits(next);
    try {
      window.localStorage.setItem(STORAGE_UNITS_KEY, next);
    } catch {
      // Ignore storage access errors
    }
  };

  const handleCheckForUpdates = () => {
    if (checkingUpdates) return;

    const handledByAndroid = AndroidBridgeClient.checkForUpdates();
    if (handledByAndroid) {
      toast("Checking for updates", {
        description: "Handed off to Android updater.",
      });
      return;
    }

    setCheckingUpdates(true);
    updateTimerRef.current = setTimeout(() => {
      setCheckingUpdates(false);
      toast("Up to date", {
        description: `Caroo v${appVersion} is the latest version.`,
      });
    }, 280);
  };

  const handleSignOut = () => {
    if (hasNativeAndroidBridge()) {
      AndroidBridgeClient.onAuthExpired();
      return;
    }
    toast("Local demo session", {
      description: "Sign-out is handled by the Android shell.",
    });
  };

  return (
    <section className="flex flex-col gap-5 px-5" aria-label="Account">
      {/* Top Back Header Row */}
      <div className="flex items-center justify-between gap-3">
        <motion.button
          type="button"
          whileHover={{ scale: 1.03 }}
          whileTap={{ scale: 0.94 }}
          transition={BACK_TRANSITION}
          onClick={onBack}
          aria-label={`Back to ${previousTabLabel}`}
          className="inline-flex items-center gap-1.5 rounded-[6px] border border-[#1F2229] bg-[#0F1115] px-2.5 py-1.5 text-[13px] font-medium text-[#F8FAFC] transition-colors duration-200 hover:border-[#2D3133] focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#F8FAFC]"
        >
          <ArrowLeft className="h-3.5 w-3.5 text-[#919093]" strokeWidth={1.75} />
          <span>{previousTabLabel}</span>
        </motion.button>
        <span className="font-mono-tech text-[11px] font-medium uppercase text-[#77777A]">
          ACCOUNT
        </span>
      </div>

      {/* Profile Header */}
      <div className="flex items-center gap-4 rounded-[8px] border border-[#1F2229] bg-[#0F1115] p-4">
        <div
          aria-hidden="true"
          className="font-display flex h-14 w-14 shrink-0 items-center justify-center rounded-full border border-[#2D3133] bg-[#171A20] text-[18px] font-semibold tracking-wide text-[#F8FAFC]"
        >
          {initials}
        </div>
        <div className="min-w-0 flex-1">
          <h1 className="font-display truncate text-[20px] font-semibold leading-6 tracking-[-0.02em] text-[#F8FAFC]">
            {mockGarage.user.display_name}
          </h1>
          <p className="font-mono-tech mt-0.5 truncate text-[12px] text-[#919093]">
            {mockGarage.user.email}
          </p>
          <span className="font-mono-tech mt-2 inline-flex items-center rounded-[4px] border border-[#1F2229] bg-[#171A20] px-2 py-0.5 text-[10px] font-medium uppercase text-[#919093]">
            LOCAL DEMO
          </span>
        </div>
      </div>

      {/* Quick Stats Row (3 compact columns) */}
      <div className="grid grid-cols-3 gap-2.5">
        <motion.button
          type="button"
          whileTap={{ scale: 0.97 }}
          transition={TAP_TRANSITION}
          onClick={() => onNavigateGarage("builds")}
          className="flex flex-col gap-1 rounded-[8px] border border-[#1F2229] bg-[#0F1115] px-3 py-3 text-left transition-colors duration-200 hover:border-[#2D3133] focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#F8FAFC]"
        >
          <span className="font-display text-[20px] font-semibold leading-6 tracking-[-0.02em] text-[#F8FAFC]">
            {stats.savedBuildsCount}
          </span>
          <span className="font-mono-tech text-[10px] font-medium uppercase leading-3 text-[#919093]">
            Saved Builds
          </span>
        </motion.button>

        <motion.button
          type="button"
          whileTap={{ scale: 0.97 }}
          transition={TAP_TRANSITION}
          onClick={() => onNavigateGarage("scans")}
          className="flex flex-col gap-1 rounded-[8px] border border-[#1F2229] bg-[#0F1115] px-3 py-3 text-left transition-colors duration-200 hover:border-[#2D3133] focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#F8FAFC]"
        >
          <span className="font-display text-[20px] font-semibold leading-6 tracking-[-0.02em] text-[#F8FAFC]">
            {stats.scansCount}
          </span>
          <span className="font-mono-tech text-[10px] font-medium uppercase leading-3 text-[#919093]">
            360° Scans
          </span>
        </motion.button>

        <motion.button
          type="button"
          whileTap={{ scale: 0.97 }}
          transition={TAP_TRANSITION}
          onClick={() => onNavigateGarage("builds")}
          className="flex flex-col gap-1 rounded-[8px] border border-[#1F2229] bg-[#0F1115] px-3 py-3 text-left transition-colors duration-200 hover:border-[#2D3133] focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#F8FAFC]"
        >
          <span className="font-display text-[20px] font-semibold leading-6 tracking-[-0.02em] text-[#F8FAFC]">
            {stats.usedGarageSlots}
            <span className="text-[13px] font-medium text-[#77777A]">
              /{MAX_GARAGE_SLOTS}
            </span>
          </span>
          <span className="font-mono-tech text-[10px] font-medium uppercase leading-3 text-[#919093]">
            Garage Slots
          </span>
        </motion.button>
      </div>

      {/* Preferences Section */}
      <div className="flex flex-col gap-2">
        <h2 className="font-mono-tech text-[11px] font-medium uppercase text-[#77777A]">
          Preferences
        </h2>

        <motion.button
          type="button"
          whileTap={{ scale: 0.97 }}
          transition={TAP_TRANSITION}
          onClick={toggleLighting}
          aria-pressed={lighting === "neutral"}
          className="flex w-full items-center justify-between gap-3 rounded-[8px] border border-[#1F2229] bg-[#0F1115] px-3.5 py-3 text-left transition-colors duration-200 hover:border-[#2D3133] focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#F8FAFC]"
        >
          <div className="flex min-w-0 items-center gap-2.5">
            <Contrast className="h-4 w-4 shrink-0 text-[#919093]" strokeWidth={1.75} />
            <span className="truncate text-[13px] font-medium text-[#F8FAFC]">
              Default Studio Lighting
            </span>
          </div>
          <span className="font-mono-tech shrink-0 rounded-[6px] border border-[#2D3133] bg-[#171A20] px-2.5 py-1 text-[11px] text-[#F8FAFC]">
            {lighting === "obsidian" ? "Dark Obsidian" : "Neutral Studio"}
          </span>
        </motion.button>

        <motion.div
          whileTap={{ scale: 0.97 }}
          transition={TAP_TRANSITION}
          className="flex items-center justify-between gap-3 rounded-[8px] border border-[#1F2229] bg-[#0F1115] px-3.5 py-2.5 transition-colors duration-200 hover:border-[#2D3133]"
        >
          <div className="flex min-w-0 items-center gap-2.5">
            <Ruler className="h-4 w-4 shrink-0 text-[#919093]" strokeWidth={1.75} />
            <span className="truncate text-[13px] font-medium text-[#F8FAFC]">
              Measurement Units
            </span>
          </div>
          <div
            role="group"
            aria-label="Measurement units"
            className="inline-flex shrink-0 items-center rounded-[6px] border border-[#1F2229] bg-[#07080A] p-0.5"
          >
            {(["metric", "imperial"] as const).map((option) => {
              const active = units === option;
              return (
                <button
                  key={option}
                  type="button"
                  onClick={() => selectUnits(option)}
                  aria-pressed={active}
                  className={cn(
                    "rounded-[4px] px-2.5 py-1 text-[11px] font-medium capitalize transition-colors duration-200 focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#F8FAFC]",
                    active
                      ? "bg-[#F8FAFC] text-[#07080A]"
                      : "text-[#919093] hover:text-[#F8FAFC]"
                  )}
                >
                  {option}
                </button>
              );
            })}
          </div>
        </motion.div>

        <div className="flex items-center justify-between gap-3 rounded-[8px] border border-[#1F2229] bg-[#0F1115] px-3.5 py-3 transition-colors duration-200 hover:border-[#2D3133]">
          <div className="flex min-w-0 items-center gap-2.5">
            <Smartphone className="h-4 w-4 shrink-0 text-[#919093]" strokeWidth={1.75} />
            <span className="truncate text-[13px] font-medium text-[#F8FAFC]">
              WebView / Bridge Status
            </span>
          </div>
          <span
            className={cn(
              "font-mono-tech inline-flex shrink-0 items-center gap-1.5 text-[11px] uppercase",
              isNativeBridge ? "text-[#F8FAFC]" : "text-[#919093]"
            )}
          >
            <span
              className="h-1.5 w-1.5 rounded-full"
              style={{
                backgroundColor: isNativeBridge ? "#10B981" : "#919093",
              }}
            />
            {isNativeBridge ? "Android Bridge" : "Web Mock"}
          </span>
        </div>
      </div>

      {/* App & Updates Section */}
      <div className="flex flex-col gap-2">
        <h2 className="font-mono-tech text-[11px] font-medium uppercase text-[#77777A]">
          App & Updates
        </h2>

        <div className="flex items-center justify-between gap-3 rounded-[8px] border border-[#1F2229] bg-[#0F1115] px-3.5 py-3">
          <div className="flex min-w-0 items-center gap-2.5">
            <Layers className="h-4 w-4 shrink-0 text-[#919093]" strokeWidth={1.75} />
            <span className="text-[13px] font-medium text-[#F8FAFC]">
              App Version
            </span>
          </div>
          <span className="font-mono-tech rounded-[4px] border border-[#1F2229] bg-[#171A20] px-2 py-0.5 text-[11px] text-[#F8FAFC]">
            v{appVersion}
          </span>
        </div>

        <motion.button
          type="button"
          whileTap={{ scale: 0.97 }}
          transition={TAP_TRANSITION}
          onClick={handleCheckForUpdates}
          disabled={checkingUpdates}
          className="flex w-full items-center justify-between gap-3 rounded-[8px] border border-[#1F2229] bg-[#0F1115] px-3.5 py-3 text-left transition-colors duration-200 hover:border-[#2D3133] focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#F8FAFC] disabled:opacity-70"
        >
          <div className="flex min-w-0 items-center gap-2.5">
            <RefreshCw
              className={cn(
                "h-4 w-4 shrink-0 text-[#919093]",
                checkingUpdates && "animate-spin"
              )}
              strokeWidth={1.75}
            />
            <span className="text-[13px] font-medium text-[#F8FAFC]">
              Check for Updates
            </span>
          </div>
          <span className="font-mono-tech inline-flex items-center gap-1 text-[11px] uppercase text-[#919093]">
            {checkingUpdates ? "CHECKING" : "CHECK"}
            <ChevronRight className="h-3.5 w-3.5 text-[#77777A]" strokeWidth={1.75} />
          </span>
        </motion.button>

        <motion.button
          type="button"
          whileTap={{ scale: 0.97 }}
          transition={TAP_TRANSITION}
          onClick={handleSignOut}
          className="mt-1 flex w-full items-center justify-center gap-2 rounded-[8px] border border-[#1F2229] bg-[#0F1115] px-4 py-3 text-[13px] font-medium text-[#FF5449] transition-colors duration-200 hover:border-[#2D3133] hover:bg-[#171A20] focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#F8FAFC]"
        >
          <LogOut className="h-4 w-4" strokeWidth={1.75} />
          <span>Sign Out</span>
        </motion.button>
      </div>
    </section>
  );
}
