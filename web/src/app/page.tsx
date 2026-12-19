"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import Link from "next/link";
import { AnimatePresence, motion } from "framer-motion";
import {
  ArrowRight,
  Camera,
  Car,
  Compass,
  Home,
  Rotate3d,
  Search,
  X,
} from "lucide-react";
import { cn } from "@/lib/utils";
import { VehicleArt } from "@/components/VehicleArt";
import { AccountView } from "@/components/AccountView";
import {
  BODY_STYLE_LABELS,
  getScanById,
  getStockVehicleById,
  mockGarage,
  stockCatalog,
} from "@/lib/mock-data";
import {
  applySafeAreaInsets,
  getStudioInitPayload,
  registerVehicleStudioBridge,
} from "@/lib/android-bridge";
import type { ScannedVehicle, StockVehicle, ZonePaint } from "@/types/studio";

type NavTab = "home" | "explore" | "scan" | "garage";
type GarageSubTab = "builds" | "scans";

const CAR_STYLES: Array<{ id: string; label: string }> = [
  { id: "hatchback", label: "Hatchback" },
  { id: "sedan", label: "Sedan" },
  { id: "suv", label: "SUV" },
  { id: "coupe", label: "Coupe" },
];

const TAB_LABELS: Record<NavTab, string> = {
  home: "Home",
  explore: "Explore",
  scan: "Scan",
  garage: "Garage",
};

const TAP_TRANSITION = { duration: 0.12, ease: "easeOut" } as const;
const VIEW_TRANSITION = { duration: 0.18, ease: "easeOut" } as const;
const ACCOUNT_TRANSITION = { duration: 0.24, ease: [0.22, 1, 0.36, 1] } as const;
const AVATAR_TRANSITION = { duration: 0.16, ease: [0.22, 1, 0.36, 1] } as const;

interface GarageCarouselItem {
  id: string;
  title: string;
  spec: string;
  href: string;
  bodyStyle: string;
  paints: Record<string, ZonePaint>;
}

function formatEditedAge(iso: string): string {
  const ts = Date.parse(iso);
  if (Number.isNaN(ts)) return "RECENT";
  const diffHours = Math.max(1, Math.round((Date.now() - ts) / 3600000));
  if (diffHours < 24) return `${diffHours}H AGO`;
  const days = Math.round(diffHours / 24);
  if (days < 30) return `${days}D AGO`;
  const date = new Date(ts);
  return date.toLocaleDateString("en-US", { month: "short", day: "numeric" }).toUpperCase();
}

function getInitials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "C";
  if (parts.length === 1) return parts[0].slice(0, 1).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

function scanStatus(scan: ScannedVehicle): { color: string; label: string } {
  if (scan.status === "processing") {
    return { color: "#F59E0B", label: `RECONSTRUCTING ${scan.progress_percent ?? 0}%` };
  }
  if (scan.status === "failed") {
    return { color: "#FF5449", label: "FAILED" };
  }
  if (scan.quality_tier === "tier_3_partial") {
    return { color: "#F59E0B", label: "PARTIAL SCAN" };
  }
  return { color: "#10B981", label: "CLEAN SCAN" };
}

function resolveCarPaints(
  basePaints: Record<string, ZonePaint>,
  overrides?: Record<string, ZonePaint>
): Record<string, ZonePaint> {
  if (!overrides) return basePaints;
  const merged: Record<string, ZonePaint> = { ...basePaints, ...overrides };
  if (overrides.unified_body && !overrides.body_main) {
    merged.body_main = overrides.unified_body;
  }
  return merged;
}

export default function HomePage() {
  const [activeTab, setActiveTab] = useState<NavTab>("home");
  const [garageSubTab, setGarageSubTab] = useState<GarageSubTab>("builds");
  const [searchQuery, setSearchQuery] = useState("");
  const [selectedBrand, setSelectedBrand] = useState("all");
  const [selectedStyle, setSelectedStyle] = useState("all");
  const [accountOpen, setAccountOpen] = useState(false);

  const activeTabRef = useRef<NavTab>(activeTab);
  const accountOpenRef = useRef<boolean>(accountOpen);
  activeTabRef.current = activeTab;
  accountOpenRef.current = accountOpen;

  useEffect(() => {
    const init = getStudioInitPayload();
    applySafeAreaInsets(init.safeAreaTop, init.safeAreaBottom);

    return registerVehicleStudioBridge({
      onBackPress: () => {
        if (accountOpenRef.current) {
          setAccountOpen(false);
          return true;
        }
        if (activeTabRef.current !== "home") {
          setActiveTab("home");
          return true;
        }
        return false;
      },
    });
  }, []);

  const carStock = useMemo(
    () => stockCatalog.vehicles.filter((v) => v.vehicle_type === "car"),
    []
  );

  const carBuilds = useMemo(
    () =>
      mockGarage.saved_builds
        .filter((b) => b.vehicle_type === "car")
        .sort((a, b) => Date.parse(b.updated_at) - Date.parse(a.updated_at)),
    []
  );

  const carScans = useMemo(
    () => mockGarage.my_scans.filter((s) => s.vehicle_type === "car"),
    []
  );

  const brands = useMemo(
    () => ["all", ...Array.from(new Set(carStock.map((v) => v.make)))],
    [carStock]
  );

  const garageItems = useMemo<GarageCarouselItem[]>(() => {
    const coveredScanIds = new Set<string>();
    const items: GarageCarouselItem[] = carBuilds.map((build) => {
      if (build.source_type === "scan") {
        coveredScanIds.add(build.vehicle_id);
      }
      const stockMatch =
        build.source_type === "stock" ? getStockVehicleById(build.vehicle_id) : undefined;
      const scanMatch =
        build.source_type === "scan" ? getScanById(build.vehicle_id) : undefined;
      const fallbackStock =
        stockMatch ?? carStock.find((v) => v.model_tag === scanMatch?.model_tag) ?? carStock[0];
      const bodyStyle = scanMatch?.body_style ?? fallbackStock?.body_style ?? "hatchback";
      const zoneCount =
        build.source_type === "scan"
          ? 1
          : stockMatch?.editable_zones.length ?? Object.keys(build.zone_paints).length;
      const basePaints = fallbackStock?.default_paints ?? {};

      return {
        id: build.id,
        title: build.build_name,
        spec: `${build.primary_finish.toUpperCase()} · ${zoneCount} ${zoneCount === 1 ? "ZONE" : "ZONES"}`,
        href: `/customizer/${build.vehicle_id}?source=${build.source_type}&buildId=${build.id}`,
        bodyStyle,
        paints: resolveCarPaints(basePaints, build.zone_paints),
      };
    });

    for (const scan of carScans) {
      if (scan.status === "completed" && !coveredScanIds.has(scan.id)) {
        const matched = carStock.find(
          (v) => v.model_tag === scan.model_tag || v.body_style === scan.body_style
        );
        items.push({
          id: scan.id,
          title: scan.name,
          spec: `${(BODY_STYLE_LABELS[scan.body_style] ?? scan.body_style).toUpperCase()} · 360° SCAN`,
          href: `/customizer/${scan.id}?source=scan`,
          bodyStyle: scan.body_style,
          paints: matched?.default_paints ?? {
            body_main: { hex: "#919093", finish: "metallic" },
          },
        });
      }
    }

    return items;
  }, [carBuilds, carScans, carStock]);

  const heroData = useMemo(() => {
    const activeBuild = carBuilds[0];
    if (activeBuild) {
      const stockMatch =
        activeBuild.source_type === "stock"
          ? getStockVehicleById(activeBuild.vehicle_id)
          : undefined;
      const scanMatch =
        activeBuild.source_type === "scan" ? getScanById(activeBuild.vehicle_id) : undefined;
      const fallbackStock =
        stockMatch ?? carStock.find((v) => v.model_tag === scanMatch?.model_tag) ?? carStock[0];

      return {
        id: activeBuild.id,
        eyebrow: `LAST EDITED · ${formatEditedAge(activeBuild.updated_at)}`,
        title: activeBuild.build_name,
        href: `/customizer/${activeBuild.vehicle_id}?source=${activeBuild.source_type}&buildId=${activeBuild.id}`,
        bodyStyle: scanMatch?.body_style ?? fallbackStock?.body_style ?? "hatchback",
        paints: resolveCarPaints(fallbackStock?.default_paints ?? {}, activeBuild.zone_paints),
      };
    }

    const firstCar = carStock[0];
    return {
      id: firstCar.id,
      eyebrow: `${(BODY_STYLE_LABELS[firstCar.body_style] ?? firstCar.body_style).toUpperCase()} · ${firstCar.editable_zones.length} ZONES`,
      title: firstCar.display_name,
      href: `/customizer/${firstCar.id}?source=stock`,
      bodyStyle: firstCar.body_style,
      paints: firstCar.default_paints,
    };
  }, [carBuilds, carStock]);

  const homeGarageItems = useMemo(
    () => garageItems.filter((item) => item.id !== heroData.id),
    [garageItems, heroData.id]
  );

  const filteredCars = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return carStock.filter((car) => {
      if (selectedBrand !== "all" && car.make !== selectedBrand) return false;
      if (selectedStyle !== "all" && car.body_style !== selectedStyle) return false;
      if (!q) return true;
      const styleLabel = (BODY_STYLE_LABELS[car.body_style] ?? car.body_style).toLowerCase();
      return (
        car.display_name.toLowerCase().includes(q) ||
        car.make.toLowerCase().includes(q) ||
        car.model.toLowerCase().includes(q) ||
        styleLabel.includes(q)
      );
    });
  }, [carStock, searchQuery, selectedBrand, selectedStyle]);

  const openStyleInExplore = (styleId: string) => {
    setSelectedStyle(styleId);
    setSelectedBrand("all");
    setSearchQuery("");
    setActiveTab("explore");
  };

  const resetExploreFilters = () => {
    setSearchQuery("");
    setSelectedBrand("all");
    setSelectedStyle("all");
  };

  const userInitials = getInitials(mockGarage.user.display_name);

  return (
    <div className="mx-auto flex min-h-dvh w-full max-w-[430px] flex-col bg-[#07080A] text-[#F8FAFC]">
      {/* Top Bar */}
      <header className="flex items-center justify-between px-5 pb-3 pt-[calc(var(--safe-area-top,16px)+8px)]">
        <button
          type="button"
          onClick={() => {
            setActiveTab("home");
            setAccountOpen(false);
          }}
          className="font-display text-[16px] font-semibold uppercase tracking-widest text-[#F8FAFC] transition-opacity duration-[120ms] ease-out hover:opacity-80"
        >
          CAROO
        </button>

        <motion.button
          type="button"
          whileHover={{ scale: 1.05 }}
          whileTap={{ scale: 0.92 }}
          transition={AVATAR_TRANSITION}
          aria-label={accountOpen ? "Close account" : "Open account"}
          aria-pressed={accountOpen}
          onClick={() => setAccountOpen((prev) => !prev)}
          className={cn(
            "relative flex h-9 w-9 items-center justify-center overflow-hidden rounded-full border text-[12px] font-medium transition-colors duration-200 focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#F8FAFC]",
            accountOpen
              ? "border-[#F8FAFC] bg-[#F8FAFC] text-[#07080A]"
              : "border-[#1F2229] bg-[#0F1115] text-[#F8FAFC] hover:border-[#2D3133]"
          )}
        >
          {userInitials}
        </motion.button>
      </header>

      {/* Main Scrollable Content (pb-28 clears fixed bottom nav) */}
      <main className="flex flex-1 flex-col pb-28">
        <AnimatePresence mode="wait">
          <motion.div
            key={accountOpen ? "account" : activeTab}
            initial={{ opacity: 0, y: 12, scale: 0.985 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 8, scale: 0.985 }}
            transition={ACCOUNT_TRANSITION}
            className="flex flex-1 flex-col gap-6"
          >
            {accountOpen ? (
              <AccountView
                initials={userInitials}
                previousTabLabel={TAB_LABELS[activeTab]}
                onBack={() => setAccountOpen(false)}
                onNavigateGarage={(subTab) => {
                  setGarageSubTab(subTab);
                  setActiveTab("garage");
                  setAccountOpen(false);
                }}
              />
            ) : (
              <>
            {activeTab === "home" && (
              <>
                {/* Hero Card: Active Build */}
                <section className="px-5" aria-label="Active build">
                  <motion.article
                    whileTap={{ scale: 0.97 }}
                    transition={TAP_TRANSITION}
                    className="relative aspect-[4/3] w-full overflow-hidden rounded-[8px] border border-[#1F2229] bg-[#0F1115] transition-colors duration-[120ms] ease-out hover:border-[#2D3133]"
                  >
                    <VehicleArt
                      vehicleType="car"
                      bodyStyle={heroData.bodyStyle}
                      paints={heroData.paints}
                      className="absolute left-1/2 top-[10%] w-[90%] -translate-x-1/2"
                    />
                    <div
                      aria-hidden="true"
                      className="pointer-events-none absolute inset-0 bg-gradient-to-t from-[#07080A] via-[#07080A]/85 to-transparent"
                    />
                    <div className="absolute inset-x-0 bottom-0 flex flex-col items-start gap-3 p-4">
                      <div className="flex w-full min-w-0 flex-col gap-1">
                        <span className="font-mono-tech text-[12px] font-medium uppercase leading-[14px] text-[#919093]">
                          {heroData.eyebrow}
                        </span>
                        <h1 className="font-display truncate text-[24px] font-semibold leading-[28px] tracking-[-0.025em] text-[#F8FAFC]">
                          {heroData.title}
                        </h1>
                      </div>
                      <Link
                        href={heroData.href}
                        className="inline-flex items-center justify-center rounded-[6px] bg-[#F8FAFC] px-4 py-2 text-[13px] font-medium leading-4 text-[#07080A] transition-opacity duration-[120ms] ease-out hover:opacity-90 active:scale-[0.98] focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#F8FAFC]"
                      >
                        Continue Build
                      </Link>
                    </div>
                  </motion.article>
                </section>

                {/* Quick Action Strip */}
                <section className="px-5" aria-label="Quick scan">
                  <motion.button
                    type="button"
                    whileTap={{ scale: 0.97 }}
                    transition={TAP_TRANSITION}
                    onClick={() => setActiveTab("scan")}
                    className="flex w-full items-center justify-between gap-3 rounded-[8px] border border-[#1F2229] bg-[#0F1115] p-4 text-left transition-colors duration-[120ms] ease-out hover:border-[#2D3133] focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#F8FAFC]"
                  >
                    <div className="flex items-center gap-3">
                      <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-[6px] border border-[#1F2229] bg-[#171A20]">
                        <Camera className="h-[18px] w-[18px] text-[#F8FAFC]" strokeWidth={1.75} />
                      </div>
                      <span className="font-display text-[16px] font-semibold leading-5 tracking-[-0.015em] text-[#F8FAFC]">
                        Scan Your Car in 360°
                      </span>
                    </div>
                    <ArrowRight className="h-5 w-5 shrink-0 text-[#919093]" strokeWidth={1.75} />
                  </motion.button>
                </section>

                {/* Horizontal Scroll Section: Your Garage (excludes active Hero build) */}
                {homeGarageItems.length > 0 && (
                  <section className="flex flex-col gap-3" aria-label="Your Garage">
                    <div className="flex items-baseline justify-between px-5">
                      <h2 className="font-display text-[16px] font-semibold leading-5 tracking-[-0.015em] text-[#F8FAFC]">
                        Your Garage
                      </h2>
                      <span className="font-mono-tech text-[12px] font-medium uppercase leading-[14px] text-[#919093]">
                        {homeGarageItems.length} {homeGarageItems.length === 1 ? "BUILD" : "BUILDS"}
                      </span>
                    </div>

                    <div className="no-scrollbar flex items-stretch gap-3 overflow-x-auto touch-pan-x px-5">
                      {homeGarageItems.map((item) => (
                        <motion.div
                          key={item.id}
                          whileTap={{ scale: 0.97 }}
                          transition={TAP_TRANSITION}
                          className="w-60 shrink-0"
                        >
                          <Link
                            href={item.href}
                            className="block overflow-hidden rounded-[8px] border border-[#1F2229] bg-[#0F1115] transition-colors duration-[120ms] ease-out hover:border-[#2D3133] focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#F8FAFC]"
                          >
                            <div className="relative aspect-video w-full overflow-hidden bg-[#07080A]">
                              <VehicleArt
                                vehicleType="car"
                                bodyStyle={item.bodyStyle}
                                paints={item.paints}
                                className="h-full w-full p-2"
                              />
                            </div>
                            <div className="flex min-w-0 flex-col gap-1 p-3">
                              <span className="font-mono-tech truncate text-[12px] font-medium uppercase leading-[14px] text-[#919093]">
                                {item.spec}
                              </span>
                              <h3 className="font-display truncate text-[16px] font-semibold leading-5 tracking-[-0.015em] text-[#F8FAFC]">
                                {item.title}
                              </h3>
                            </div>
                          </Link>
                        </motion.div>
                      ))}
                    </div>
                  </section>
                )}

                {/* Grid Section: Browse Styles (2x2) */}
                <section className="flex flex-col gap-3 px-5" aria-label="Browse Styles">
                  <h2 className="font-display text-[16px] font-semibold leading-5 tracking-[-0.015em] text-[#F8FAFC]">
                    Browse Styles
                  </h2>

                  <div className="grid grid-cols-2 gap-3">
                    {CAR_STYLES.map((style) => {
                      const sampleCar =
                        carStock.find((v) => v.body_style === style.id) ?? carStock[0];
                      return (
                        <motion.button
                          key={style.id}
                          type="button"
                          whileTap={{ scale: 0.97 }}
                          transition={TAP_TRANSITION}
                          onClick={() => openStyleInExplore(style.id)}
                          className="relative aspect-video overflow-hidden rounded-[8px] border border-[#1F2229] bg-[#0F1115] text-left transition-colors duration-[120ms] ease-out hover:border-[#2D3133] focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#F8FAFC]"
                        >
                          <VehicleArt
                            vehicleType="car"
                            bodyStyle={style.id}
                            paints={sampleCar.default_paints}
                            className="h-full w-full p-1.5"
                          />
                          <div
                            aria-hidden="true"
                            className="pointer-events-none absolute inset-0 bg-gradient-to-t from-[#07080A] via-[#07080A]/50 to-transparent"
                          />
                          <span className="font-display absolute bottom-3 left-3 text-[16px] font-semibold leading-5 tracking-[-0.015em] text-[#F8FAFC]">
                            {style.label}
                          </span>
                        </motion.button>
                      );
                    })}
                  </div>
                </section>
              </>
            )}

            {activeTab === "explore" && (
              <section className="flex flex-col gap-3.5 px-5" aria-label="Explore cars">
                <div className="flex items-baseline justify-between">
                  <h1 className="font-display text-[24px] font-semibold leading-[28px] tracking-[-0.025em] text-[#F8FAFC]">
                    Explore Cars
                  </h1>
                  <span className="font-mono-tech text-[12px] font-medium uppercase leading-[14px] text-[#919093]">
                    {filteredCars.length} {filteredCars.length === 1 ? "MODEL" : "MODELS"}
                  </span>
                </div>

                {/* Compact Filter Bar */}
                <div className="flex flex-col gap-2.5">
                  {/* Search Input */}
                  <div className="flex items-center gap-2 rounded-[8px] border border-[#1F2229] bg-[#0F1115] px-3 py-2.5 transition-colors duration-[120ms] ease-out focus-within:border-[#2D3133]">
                    <Search className="h-4 w-4 shrink-0 text-[#919093]" strokeWidth={1.75} />
                    <input
                      type="text"
                      value={searchQuery}
                      onChange={(e) => setSearchQuery(e.target.value)}
                      placeholder="Search cars, brands, styles..."
                      className="w-full bg-transparent text-[14px] text-[#F8FAFC] placeholder:text-[#77777A] focus:outline-none"
                    />
                    {searchQuery && (
                      <button
                        type="button"
                        aria-label="Clear search"
                        onClick={() => setSearchQuery("")}
                        className="text-[#919093] transition-colors duration-[120ms] ease-out hover:text-[#F8FAFC]"
                      >
                        <X className="h-4 w-4" />
                      </button>
                    )}
                  </div>

                  {/* Body Style Underline Tabs */}
                  <div className="no-scrollbar flex items-center gap-1 overflow-x-auto touch-pan-x border-b border-[#1F2229]">
                    {[{ id: "all", label: "All" }, ...CAR_STYLES].map((style) => {
                      const active = selectedStyle === style.id;
                      return (
                        <button
                          key={style.id}
                          type="button"
                          onClick={() => setSelectedStyle(style.id)}
                          className={cn(
                            "relative shrink-0 px-3 pb-2.5 pt-1 text-[13px] font-medium transition-colors duration-[120ms] ease-out",
                            active ? "text-[#F8FAFC]" : "text-[#77777A] hover:text-[#919093]"
                          )}
                        >
                          {style.label}
                          {active && (
                            <motion.span
                              layoutId="explore-style-pill"
                              transition={{ type: "spring", stiffness: 500, damping: 38 }}
                              className="absolute inset-x-2 -bottom-px h-[2px] rounded-full bg-[#F8FAFC]"
                            />
                          )}
                        </button>
                      );
                    })}
                  </div>

                  {/* Brand Ghost Strip */}
                  <div className="no-scrollbar flex items-center gap-1.5 overflow-x-auto touch-pan-x">
                    {brands.map((brand) => {
                      const active = selectedBrand === brand;
                      return (
                        <button
                          key={brand}
                          type="button"
                          onClick={() => setSelectedBrand(brand)}
                          className={cn(
                            "shrink-0 rounded-[6px] border px-2.5 py-1 text-[12px] font-medium leading-4 transition-colors duration-[120ms] ease-out",
                            active
                              ? "border-[#2D3133] bg-[#171A20] text-[#F8FAFC]"
                              : "border-transparent bg-transparent text-[#77777A] hover:border-[#1F2229] hover:text-[#919093]"
                          )}
                        >
                          {brand === "all" ? "All" : brand}
                        </button>
                      );
                    })}
                  </div>
                </div>

                {/* Tighter 2-Column Showroom Grid */}
                {filteredCars.length > 0 ? (
                  <div className="grid grid-cols-2 gap-3 pt-0.5">
                    {filteredCars.map((car: StockVehicle) => {
                      const spec = `${(BODY_STYLE_LABELS[car.body_style] ?? car.body_style).toUpperCase()} · ${car.editable_zones.length} ZONES`;
                      return (
                        <motion.div
                          key={car.id}
                          whileTap={{ scale: 0.96 }}
                          transition={TAP_TRANSITION}
                        >
                          <Link
                            href={`/customizer/${car.id}?source=stock`}
                            className="group flex flex-col overflow-hidden rounded-[8px] border border-[#1F2229] bg-[#0F1115] transition-colors duration-[120ms] ease-out hover:border-[#2D3133] focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#F8FAFC]"
                          >
                            <div className="relative aspect-[4/3] w-full overflow-hidden bg-[#07080A]">
                              <div
                                aria-hidden="true"
                                className="pointer-events-none absolute inset-0 bg-[radial-gradient(circle_at_50%_55%,rgba(255,255,255,0.07)_0%,rgba(7,8,10,0)_72%)]"
                              />
                              <VehicleArt
                                vehicleType="car"
                                bodyStyle={car.body_style}
                                paints={car.default_paints}
                                className="relative z-10 h-full w-full p-2"
                              />
                            </div>
                            <div className="flex min-w-0 flex-col gap-0.5 p-2.5">
                              <h2 className="font-display truncate text-[14px] font-semibold leading-5 tracking-[-0.01em] text-[#F8FAFC]">
                                {car.display_name}
                              </h2>
                              <span className="font-mono-tech truncate text-[11px] font-medium uppercase leading-[14px] text-[#919093]">
                                {spec}
                              </span>
                            </div>
                          </Link>
                        </motion.div>
                      );
                    })}
                  </div>
                ) : (
                  <div className="flex flex-col items-center gap-3 rounded-[8px] border border-[#1F2229] bg-[#0F1115] px-4 py-12 text-center">
                    <p className="text-[14px] text-[#919093]">
                      No cars match the current filters.
                    </p>
                    <button
                      type="button"
                      onClick={resetExploreFilters}
                      className="inline-flex items-center justify-center rounded-[6px] bg-[#F8FAFC] px-4 py-2 text-[13px] font-medium text-[#07080A] transition-opacity duration-[120ms] ease-out hover:opacity-90"
                    >
                      Reset filters
                    </button>
                  </div>
                )}
              </section>
            )}

            {activeTab === "scan" && (
              <section className="flex flex-col gap-4 px-5" aria-label="360 degree car scan">
                <h1 className="font-display text-[24px] font-semibold leading-[28px] tracking-[-0.025em] text-[#F8FAFC]">
                  Scan 360°
                </h1>

                <div className="flex flex-col gap-3 rounded-[8px] border border-[#1F2229] bg-[#0F1115] p-4">
                  <div className="flex h-10 w-10 items-center justify-center rounded-[6px] border border-[#1F2229] bg-[#171A20]">
                    <Rotate3d className="h-5 w-5 text-[#F8FAFC]" strokeWidth={1.75} />
                  </div>
                  <h2 className="font-display text-[16px] font-semibold leading-5 text-[#F8FAFC]">
                    Capture your car in 360°
                  </h2>
                  <p className="text-[14px] leading-5 text-[#919093]">
                    Live camera capture runs inside the Caroo Android shell. You can open any completed car scan below in the studio customizer.
                  </p>
                </div>

                <div className="flex flex-col gap-3">
                  <span className="font-mono-tech text-[12px] font-medium uppercase leading-[14px] text-[#77777A]">
                    Car Scans · {carScans.length}
                  </span>
                  {carScans.map((scan) => {
                    const st = scanStatus(scan);
                    const matched = carStock.find(
                      (v) => v.model_tag === scan.model_tag || v.body_style === scan.body_style
                    );
                    const paints = matched?.default_paints ?? {
                      body_main: { hex: "#919093", finish: "metallic" },
                    };
                    const cardBody = (
                      <div className="overflow-hidden rounded-[8px] border border-[#1F2229] bg-[#0F1115] transition-colors duration-[120ms] ease-out hover:border-[#2D3133]">
                        <div className="relative aspect-[16/9] w-full overflow-hidden bg-[#07080A]">
                          <VehicleArt
                            vehicleType="car"
                            bodyStyle={scan.body_style}
                            paints={paints}
                            className="absolute left-1/2 top-[8%] w-[82%] -translate-x-1/2"
                          />
                          <div
                            aria-hidden="true"
                            className="pointer-events-none absolute inset-x-0 bottom-0 h-1/2 bg-gradient-to-t from-[#0F1115] to-transparent"
                          />
                          <span className="font-mono-tech absolute right-3 top-3 inline-flex items-center gap-1.5 rounded-[6px] border border-[#1F2229] bg-[#07080A]/90 px-2.5 py-1 text-[10px] font-medium uppercase text-[#F8FAFC]">
                            <span
                              className="inline-block h-1.5 w-1.5 rounded-full"
                              style={{ backgroundColor: st.color }}
                            />
                            {st.label}
                          </span>
                        </div>
                        <div className="flex flex-col gap-2.5 p-3.5">
                          <div className="flex items-center justify-between gap-3">
                            <div className="min-w-0 flex-1">
                              <h3 className="font-display truncate text-[16px] font-semibold leading-5 text-[#F8FAFC]">
                                {scan.name}
                              </h3>
                              <p className="font-mono-tech mt-0.5 truncate text-[11px] uppercase text-[#919093]">
                                {scan.detected_make} {scan.detected_model} · {Math.round(scan.confidence * 100)}% MATCH
                              </p>
                            </div>
                            {scan.status === "completed" && (
                              <span className="inline-flex shrink-0 items-center gap-1 rounded-[6px] border border-[#1F2229] bg-[#171A20] px-2.5 py-1.5 text-[12px] font-medium text-[#F8FAFC]">
                                Open
                                <ArrowRight className="h-3.5 w-3.5" strokeWidth={1.75} />
                              </span>
                            )}
                          </div>
                          {scan.status === "processing" && (
                            <div className="h-[2px] w-full overflow-hidden rounded-full bg-[#1F2229]">
                              <div
                                className="h-full bg-[#F59E0B]"
                                style={{ width: `${scan.progress_percent ?? 0}%` }}
                              />
                            </div>
                          )}
                          {scan.status === "failed" && scan.error_message && (
                            <p className="text-[12px] leading-4 text-[#919093]">{scan.error_message}</p>
                          )}
                        </div>
                      </div>
                    );

                    return scan.status === "completed" ? (
                      <motion.div
                        key={scan.id}
                        whileTap={{ scale: 0.97 }}
                        transition={TAP_TRANSITION}
                      >
                        <Link href={`/customizer/${scan.id}?source=scan`} className="block">
                          {cardBody}
                        </Link>
                      </motion.div>
                    ) : (
                      <div key={scan.id}>{cardBody}</div>
                    );
                  })}
                </div>
              </section>
            )}

            {activeTab === "garage" && (
              <section className="flex flex-col gap-5 px-5" aria-label="Garage">
                <div className="flex flex-col gap-3">
                  <h1 className="font-display text-[24px] font-semibold leading-[28px] tracking-[-0.025em] text-[#F8FAFC]">
                    Your Garage
                  </h1>

                  {/* Underlined sub-tabs */}
                  <div className="flex gap-6 border-b border-[#1F2229]">
                    {(
                      [
                        { id: "builds", label: "SAVED BUILDS" },
                        { id: "scans", label: "CAR SCANS" },
                      ] as const
                    ).map((sub) => {
                      const active = garageSubTab === sub.id;
                      return (
                        <button
                          key={sub.id}
                          type="button"
                          onClick={() => setGarageSubTab(sub.id)}
                          className={cn(
                            "relative pb-2.5 text-[12px] font-semibold tracking-[0.1em] transition-colors duration-[120ms] ease-out",
                            active ? "text-[#F8FAFC]" : "text-[#77777A] hover:text-[#919093]"
                          )}
                        >
                          {sub.label}
                          {active && (
                            <motion.span
                              layoutId="garage-subtab"
                              className="absolute inset-x-0 -bottom-px h-[2px] bg-[#F8FAFC]"
                              transition={{ type: "spring", stiffness: 500, damping: 38 }}
                            />
                          )}
                        </button>
                      );
                    })}
                  </div>
                </div>

                <AnimatePresence mode="wait">
                  {garageSubTab === "builds" ? (
                    <motion.div
                      key="garage-builds"
                      initial={{ opacity: 0, y: 6 }}
                      animate={{ opacity: 1, y: 0 }}
                      exit={{ opacity: 0, y: -4 }}
                      transition={VIEW_TRANSITION}
                      className="flex flex-col gap-3"
                    >
                      {carBuilds.map((build) => {
                        const stockMatch =
                          build.source_type === "stock"
                            ? getStockVehicleById(build.vehicle_id)
                            : undefined;
                        const scanMatch =
                          build.source_type === "scan"
                            ? getScanById(build.vehicle_id)
                            : undefined;
                        const fallbackStock =
                          stockMatch ??
                          carStock.find((v) => v.model_tag === scanMatch?.model_tag) ??
                          carStock[0];
                        const bodyStyle =
                          scanMatch?.body_style ?? fallbackStock?.body_style ?? "hatchback";
                        const zoneCount =
                          build.source_type === "scan"
                            ? 1
                            : stockMatch?.editable_zones.length ??
                              Object.keys(build.zone_paints).length;
                        const paints = resolveCarPaints(
                          fallbackStock?.default_paints ?? {},
                          build.zone_paints
                        );

                        return (
                          <motion.div
                            key={build.id}
                            whileTap={{ scale: 0.97 }}
                            transition={TAP_TRANSITION}
                          >
                            <Link
                              href={`/customizer/${build.vehicle_id}?source=${build.source_type}&buildId=${build.id}`}
                              className="group block overflow-hidden rounded-[8px] border border-[#1F2229] bg-[#0F1115] transition-colors duration-[120ms] ease-out hover:border-[#2D3133] focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#F8FAFC]"
                            >
                              <div className="relative aspect-[16/9] w-full overflow-hidden bg-[#07080A]">
                                <VehicleArt
                                  vehicleType="car"
                                  bodyStyle={bodyStyle}
                                  paints={paints}
                                  className="absolute left-1/2 top-[8%] w-[84%] -translate-x-1/2"
                                />
                                <div
                                  aria-hidden="true"
                                  className="pointer-events-none absolute inset-x-0 bottom-0 h-1/2 bg-gradient-to-t from-[#0F1115] to-transparent"
                                />
                              </div>
                              <div className="flex items-center justify-between gap-3 p-3.5">
                                <div className="min-w-0 flex-1">
                                  <h2 className="font-display truncate text-[16px] font-semibold leading-5 text-[#F8FAFC]">
                                    {build.build_name}
                                  </h2>
                                  <p className="font-mono-tech mt-1 truncate text-[11px] uppercase text-[#919093]">
                                    {build.primary_finish} · {zoneCount}{" "}
                                    {zoneCount === 1 ? "ZONE" : "ZONES"} ·{" "}
                                    {build.source_type === "scan" ? "360° SCAN" : "STOCK"}
                                  </p>
                                </div>
                                <span className="inline-flex shrink-0 items-center gap-1 rounded-[6px] border border-[#1F2229] bg-[#171A20] px-2.5 py-1.5 text-[12px] font-medium text-[#F8FAFC] transition-colors duration-[120ms] ease-out group-hover:border-[#2D3133]">
                                  Open
                                  <ArrowRight className="h-3.5 w-3.5" strokeWidth={1.75} />
                                </span>
                              </div>
                            </Link>
                          </motion.div>
                        );
                      })}
                    </motion.div>
                  ) : (
                    <motion.div
                      key="garage-scans"
                      initial={{ opacity: 0, y: 6 }}
                      animate={{ opacity: 1, y: 0 }}
                      exit={{ opacity: 0, y: -4 }}
                      transition={VIEW_TRANSITION}
                      className="flex flex-col gap-3"
                    >
                      {carScans.map((scan) => {
                        const st = scanStatus(scan);
                        const matched = carStock.find(
                          (v) =>
                            v.model_tag === scan.model_tag || v.body_style === scan.body_style
                        );
                        const paints = matched?.default_paints ?? {
                          body_main: { hex: "#919093", finish: "metallic" },
                        };

                        const cardInner = (
                          <div className="group overflow-hidden rounded-[8px] border border-[#1F2229] bg-[#0F1115] transition-colors duration-[120ms] ease-out hover:border-[#2D3133]">
                            <div className="relative aspect-[16/9] w-full overflow-hidden bg-[#07080A]">
                              <VehicleArt
                                vehicleType="car"
                                bodyStyle={scan.body_style}
                                paints={paints}
                                className="absolute left-1/2 top-[8%] w-[84%] -translate-x-1/2"
                              />
                              <div
                                aria-hidden="true"
                                className="pointer-events-none absolute inset-x-0 bottom-0 h-1/2 bg-gradient-to-t from-[#0F1115] to-transparent"
                              />
                              <span className="font-mono-tech absolute right-3 top-3 inline-flex items-center gap-1.5 rounded-[6px] border border-[#1F2229] bg-[#07080A]/90 px-2.5 py-1 text-[10px] font-medium uppercase text-[#F8FAFC]">
                                <span
                                  className="inline-block h-1.5 w-1.5 rounded-full"
                                  style={{ backgroundColor: st.color }}
                                />
                                {st.label}
                              </span>
                            </div>

                            <div className="flex flex-col gap-2.5 p-3.5">
                              <div className="flex items-center justify-between gap-3">
                                <div className="min-w-0 flex-1">
                                  <h2 className="font-display truncate text-[16px] font-semibold leading-5 text-[#F8FAFC]">
                                    {scan.name}
                                  </h2>
                                  <p className="font-mono-tech mt-1 truncate text-[11px] uppercase text-[#919093]">
                                    {scan.detected_make} {scan.detected_model} ·{" "}
                                    {Math.round(scan.confidence * 100)}% MATCH
                                  </p>
                                </div>
                                {scan.status === "completed" && (
                                  <span className="inline-flex shrink-0 items-center gap-1 rounded-[6px] border border-[#1F2229] bg-[#171A20] px-2.5 py-1.5 text-[12px] font-medium text-[#F8FAFC] transition-colors duration-[120ms] ease-out group-hover:border-[#2D3133]">
                                    Open
                                    <ArrowRight className="h-3.5 w-3.5" strokeWidth={1.75} />
                                  </span>
                                )}
                              </div>

                              {scan.status === "processing" && (
                                <div className="h-[2px] w-full overflow-hidden rounded-full bg-[#1F2229]">
                                  <div
                                    className="h-full bg-[#F59E0B]"
                                    style={{ width: `${scan.progress_percent ?? 0}%` }}
                                  />
                                </div>
                              )}

                              {scan.status === "failed" && (
                                <div className="flex flex-col gap-2">
                                  {scan.error_message && (
                                    <p className="text-[12px] leading-4 text-[#919093]">
                                      {scan.error_message}
                                    </p>
                                  )}
                                  {scan.fallback_stock_id && (
                                    <Link
                                      href={`/customizer/${scan.fallback_stock_id}?source=stock`}
                                      className="inline-flex h-8 w-fit items-center rounded-[6px] bg-[#F8FAFC] px-3 text-[12px] font-semibold text-[#07080A] transition-opacity duration-[120ms] ease-out hover:opacity-90"
                                    >
                                      Customize stock model
                                    </Link>
                                  )}
                                </div>
                              )}
                            </div>
                          </div>
                        );

                        return scan.status === "completed" ? (
                          <motion.div
                            key={scan.id}
                            whileTap={{ scale: 0.97 }}
                            transition={TAP_TRANSITION}
                          >
                            <Link
                              href={`/customizer/${scan.id}?source=scan`}
                              className="block focus-visible:outline focus-visible:outline-2 focus-visible:outline-[#F8FAFC]"
                            >
                              {cardInner}
                            </Link>
                          </motion.div>
                        ) : (
                          <div key={scan.id}>{cardInner}</div>
                        );
                      })}
                    </motion.div>
                  )}
                </AnimatePresence>
              </section>
            )}
              </>
            )}
          </motion.div>
        </AnimatePresence>
      </main>

      {/* Fixed Bottom Navigation Bar: 4-slot frosted obsidian dock */}
      <nav
        aria-label="Primary navigation"
        className="fixed bottom-0 left-1/2 z-50 w-full max-w-[430px] -translate-x-1/2 border-t border-[#1F2229] bg-[#0B0D11]/95 px-5 pb-[max(0.75rem,var(--safe-area-bottom,0px))] pt-2 backdrop-blur-xl"
      >
        <div className="grid grid-cols-4 items-center">
          {(
            [
              { id: "home", label: "Home", Icon: Home },
              { id: "explore", label: "Explore", Icon: Compass },
              { id: "scan", label: "Scan", Icon: Rotate3d },
              { id: "garage", label: "Garage", Icon: Car },
            ] as const
          ).map(({ id, label, Icon }) => {
            const active = activeTab === id;
            return (
              <motion.button
                key={id}
                type="button"
                whileTap={{ scale: 0.94 }}
                transition={TAP_TRANSITION}
                aria-label={id === "scan" ? "Scan your car in 360°" : label}
                aria-current={active ? "page" : undefined}
                onClick={() => {
                  setActiveTab(id);
                  setAccountOpen(false);
                }}
                className="group relative flex flex-col items-center justify-center gap-1 py-1 focus-visible:outline-none"
              >
                <span className="relative flex h-6 w-11 items-center justify-center">
                  {active && (
                    <motion.span
                      layoutId="nav-active-circle"
                      transition={{ type: "spring", stiffness: 420, damping: 32 }}
                      className="pointer-events-none absolute -top-5 left-0 h-11 w-11 rounded-full bg-[#F8FAFC] shadow-lg ring-4 ring-[#07080A]"
                    />
                  )}
                  <span
                    className={cn(
                      "relative z-10 flex items-center justify-center transition-transform duration-150 ease-out",
                      active
                        ? "-translate-y-[10px] text-[#07080A]"
                        : "translate-y-0 text-[#77777A] group-hover:text-[#F8FAFC]"
                    )}
                  >
                    <Icon className="h-5 w-5" strokeWidth={active ? 2.1 : 1.75} />
                  </span>
                </span>
                <span
                  className={cn(
                    "text-[12px] leading-4 transition-colors duration-[120ms] ease-out",
                    active ? "font-semibold text-[#F8FAFC]" : "font-medium text-[#77777A]"
                  )}
                >
                  {label}
                </span>
              </motion.button>
            );
          })}
        </div>
      </nav>
    </div>
  );
}
