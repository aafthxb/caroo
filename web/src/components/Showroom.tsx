"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { motion } from "framer-motion";
import { cn } from "@/lib/utils";
import { VehicleArt } from "@/components/VehicleArt";
import { BODY_STYLE_LABELS, mockGarage, stockCatalog } from "@/lib/mock-data";
import type { ScannedVehicle, StockVehicle } from "@/types/studio";

type Tab = "cars" | "bikes" | "garage";

const TABS: Array<{ id: Tab; label: string }> = [
  { id: "cars", label: "CARS" },
  { id: "bikes", label: "BIKES" },
  { id: "garage", label: "GARAGE" },
];

const FILTERS: Record<"cars" | "bikes", Array<{ id: string; label: string }>> = {
  cars: [
    { id: "all", label: "All" },
    { id: "hatchback", label: "Hatchback" },
    { id: "sedan", label: "Sedan" },
    { id: "suv", label: "SUV" },
    { id: "coupe", label: "Coupe" },
  ],
  bikes: [
    { id: "all", label: "All" },
    { id: "street_bike", label: "Street" },
    { id: "sport_bike", label: "Sport" },
    { id: "cruiser", label: "Cruiser" },
  ],
};

function Dot({ color }: { color: string }) {
  return <span className="inline-block h-1.5 w-1.5 shrink-0 rounded-full" style={{ backgroundColor: color }} />;
}

function VehicleCard({ vehicle }: { vehicle: StockVehicle }) {
  const spec = `${(BODY_STYLE_LABELS[vehicle.body_style] ?? vehicle.body_style).toUpperCase()} · ${vehicle.editable_zones.length} ZONES`;
  return (
    <Link
      href={`/customizer/${vehicle.id}?source=stock`}
      className="surface group relative block aspect-[16/9] overflow-hidden rounded-[8px] transition-colors hover:border-white/20"
    >
      <div
        className="pointer-events-none absolute inset-0"
        style={{
          background:
            "radial-gradient(60% 38% at 50% 82%, rgba(255,246,235,0.11), transparent 70%), radial-gradient(70% 50% at 50% 0%, rgba(255,255,255,0.05), transparent 70%)",
        }}
      />
      <VehicleArt
        vehicleType={vehicle.vehicle_type}
        bodyStyle={vehicle.body_style}
        paints={vehicle.default_paints}
        className="absolute left-1/2 top-[6%] w-[84%] -translate-x-1/2"
      />
      <div className="absolute inset-x-0 bottom-0 flex flex-col gap-1 bg-gradient-to-t from-[#0F1115] via-[#0F1115]/80 to-transparent px-4 pb-3.5 pt-8">
        <h2 className="font-display text-[19px] font-bold leading-none text-[#F8FAFC]">
          {vehicle.display_name}
        </h2>
        <p className="font-mono-tech text-[10px] uppercase text-[#525866]">{spec}</p>
      </div>
    </Link>
  );
}

function scanStatus(scan: ScannedVehicle) {
  if (scan.status === "processing")
    return { color: "#F59E0B", label: `RECONSTRUCTING ${scan.progress_percent ?? 0}%` };
  if (scan.status === "failed") return { color: "#EF4444", label: "FAILED" };
  if (scan.quality_tier === "tier_3_partial") return { color: "#F59E0B", label: "PARTIAL SCAN" };
  return { color: "#10B981", label: "CLEAN SCAN" };
}

function GarageView() {
  return (
    <div className="space-y-8">
      <section>
        <h2 className="font-mono-tech mb-3 text-[10px] uppercase text-[#525866]">
          Saved builds · {mockGarage.saved_builds.length}
        </h2>
        <div className="space-y-2">
          {mockGarage.saved_builds.map((build) => (
            <Link
              key={build.id}
              href={`/customizer/${build.vehicle_id}?source=${build.source_type}&buildId=${build.id}`}
              className="surface flex items-center gap-3 rounded-[8px] p-3 transition-colors hover:border-white/20"
            >
              <span
                className="h-9 w-9 shrink-0 rounded-full border border-white/15"
                style={{ backgroundColor: build.primary_swatch }}
              />
              <div className="min-w-0 flex-1">
                <div className="font-display truncate text-[15px] font-semibold text-[#F8FAFC]">
                  {build.build_name}
                </div>
                <div className="font-mono-tech mt-0.5 text-[10px] uppercase text-[#525866]">
                  {build.primary_swatch} · {build.primary_finish} · {build.source_type === "scan" ? "360° SCAN" : "STOCK"}
                </div>
              </div>
            </Link>
          ))}
        </div>
      </section>

      <section>
        <h2 className="font-mono-tech mb-3 text-[10px] uppercase text-[#525866]">
          Scans · {mockGarage.my_scans.length}
        </h2>
        <div className="space-y-2">
          {mockGarage.my_scans.map((scan) => {
            const st = scanStatus(scan);
            const body = (
              <>
                <div className="flex items-center justify-between gap-3">
                  <div className="font-display truncate text-[15px] font-semibold text-[#F8FAFC]">{scan.name}</div>
                  <span className="font-mono-tech flex shrink-0 items-center gap-1.5 text-[10px] uppercase text-[#8A909E]">
                    <Dot color={st.color} />
                    {st.label}
                  </span>
                </div>
                <div className="font-mono-tech mt-1 text-[10px] uppercase text-[#525866]">
                  {scan.detected_make} {scan.detected_model} · {Math.round(scan.confidence * 100)}% MATCH
                </div>
                {scan.status === "processing" && (
                  <div className="mt-2.5 h-[2px] w-full overflow-hidden bg-white/10">
                    <div className="h-full bg-[#F59E0B]" style={{ width: `${scan.progress_percent ?? 0}%` }} />
                  </div>
                )}
                {scan.status === "failed" && (
                  <p className="mt-2 text-xs text-[#8A909E]">{scan.error_message}</p>
                )}
              </>
            );
            if (scan.status === "completed") {
              return (
                <Link
                  key={scan.id}
                  href={`/customizer/${scan.id}?source=scan`}
                  className="surface block rounded-[8px] p-3 transition-colors hover:border-white/20"
                >
                  {body}
                </Link>
              );
            }
            return (
              <div key={scan.id} className="surface rounded-[8px] p-3">
                {body}
                {scan.status === "failed" && scan.fallback_stock_id && (
                  <Link
                    href={`/customizer/${scan.fallback_stock_id}?source=stock`}
                    className="mt-3 inline-flex h-8 items-center rounded-[6px] bg-[#F8FAFC] px-3 text-xs font-semibold text-[#07080A]"
                  >
                    Customize matching stock model
                  </Link>
                )}
              </div>
            );
          })}
        </div>
      </section>
    </div>
  );
}

export function Showroom() {
  const [tab, setTab] = useState<Tab>("cars");
  const [filter, setFilter] = useState("all");

  const vehicles = useMemo(() => {
    if (tab === "garage") return [];
    const type = tab === "cars" ? "car" : "bike";
    return stockCatalog.vehicles.filter(
      (v) => v.vehicle_type === type && (filter === "all" || v.body_style === filter)
    );
  }, [tab, filter]);

  return (
    <main className="mx-auto min-h-dvh w-full max-w-[480px] bg-[#07080A] pb-12">
      <header className="sticky top-0 z-20 bg-[#07080A]/90 backdrop-blur-xl">
        <div className="flex items-center justify-between px-5 pt-[calc(var(--safe-area-top,16px)+4px)]">
          <span className="font-display text-[13px] font-bold tracking-[0.34em] text-[#F8FAFC]">CAROO</span>
          <span className="font-mono-tech text-[10px] text-[#525866]">v0.1</span>
        </div>
        <nav className="mt-3 flex gap-6 border-b border-white/[0.07] px-5">
          {TABS.map((t) => (
            <button
              key={t.id}
              type="button"
              onClick={() => {
                setTab(t.id);
                setFilter("all");
              }}
              className={cn(
                "relative pb-3 text-[12px] font-medium tracking-[0.14em] transition-colors",
                tab === t.id ? "text-[#F8FAFC]" : "text-[#525866] hover:text-[#8A909E]"
              )}
            >
              {t.label}
              {tab === t.id && (
                <motion.span
                  layoutId="showroom-tab"
                  className="absolute inset-x-0 -bottom-px h-[1.5px] bg-[#F8FAFC]"
                  transition={{ type: "spring", stiffness: 420, damping: 36 }}
                />
              )}
            </button>
          ))}
        </nav>
        {tab !== "garage" && (
          <div className="no-scrollbar flex gap-1.5 overflow-x-auto px-5 py-3">
            {FILTERS[tab].map((f) => (
              <button
                key={f.id}
                type="button"
                onClick={() => setFilter(f.id)}
                className={cn(
                  "shrink-0 rounded-[6px] border px-3 py-1.5 text-xs font-medium transition-colors",
                  filter === f.id
                    ? "border-white/25 bg-[#171A21] text-[#F8FAFC] shadow-[inset_0_1px_0_rgba(255,255,255,0.06)]"
                    : "border-transparent text-[#8A909E] hover:text-[#F8FAFC]"
                )}
              >
                {f.label}
              </button>
            ))}
          </div>
        )}
      </header>

      <div className="px-5 pt-3">
        {tab === "garage" ? (
          <GarageView />
        ) : (
          <div className="space-y-4">
            {vehicles.map((v) => (
              <VehicleCard key={v.id} vehicle={v} />
            ))}
            {vehicles.length === 0 && (
              <p className="py-16 text-center text-sm text-[#8A909E]">No models in this category yet.</p>
            )}
          </div>
        )}
      </div>
    </main>
  );
}
