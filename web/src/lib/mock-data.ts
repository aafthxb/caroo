import stockCatalogJson from "@/data/mocks/stock-catalog.json";
import partsCatalogJson from "@/data/mocks/parts-catalog.json";
import mockGarageJson from "@/data/mocks/mock-garage.json";
import type {
  CuratedSwatch,
  CustomizerVehicle,
  KitPreset,
  MockGarage,
  PaintFinish,
  PartsCatalog,
  SavedBuild,
  ScannedVehicle,
  SourceType,
  StockCatalog,
  StockVehicle,
  VehiclePart,
  VehicleType,
  ZonePaint,
} from "@/types/studio";

export const stockCatalog = stockCatalogJson as unknown as StockCatalog;
export const partsCatalog = partsCatalogJson as unknown as PartsCatalog;
export const mockGarage = mockGarageJson as unknown as MockGarage;

export const CURATED_SWATCHES: CuratedSwatch[] = partsCatalog.curated_swatches;

export const ZONE_LABELS: Record<string, string> = {
  body_main: "Body",
  roof: "Roof",
  hood: "Hood",
  rims: "Rims",
  brake_calipers: "Calipers",
  window_tint: "Tint",
  fuel_tank: "Tank",
  front_fairing: "Fairing",
  fenders: "Fenders",
  frame_accents: "Frame",
  wheels: "Wheels",
  unified_body: "Unified Body Tint",
};

export const SLOT_LABELS: Record<string, string> = {
  wheels: "Wheels",
  spoiler: "Spoiler",
  front_lip: "Front Lip",
  roof_rails: "Roof Rails",
  side_skirts: "Side Skirts",
  exhaust: "Exhaust",
  mirrors: "Mirrors",
  visor: "Visor",
};

export const BODY_STYLE_LABELS: Record<string, string> = {
  hatchback: "Hatchback",
  sedan: "Sedan",
  suv: "SUV",
  coupe: "Coupe",
  street_bike: "Street",
  sport_bike: "Sport",
  cruiser: "Cruiser",
};

export function getZoneLabel(zone: string): string {
  return ZONE_LABELS[zone] ?? zone.replace(/_/g, " ");
}

export function getSlotLabel(slot: string): string {
  return SLOT_LABELS[slot] ?? slot.replace(/_/g, " ");
}

export function getPrimaryZoneKey(vehicle: CustomizerVehicle): string {
  if (vehicle.source_type === "scan") return "unified_body";
  return vehicle.vehicle_type === "car" ? "body_main" : "fuel_tank";
}

export function getAvailableFinishes(sourceType: SourceType): PaintFinish[] {
  if (sourceType === "scan") {
    return ["gloss", "matte", "metallic"];
  }
  return ["gloss", "matte", "metallic", "carbon"];
}

export function getStockVehicleById(id: string): StockVehicle | undefined {
  return stockCatalog.vehicles.find((v) => v.id === id);
}

export function getScanById(id: string): ScannedVehicle | undefined {
  return mockGarage.my_scans.find((s) => s.id === id);
}

export function getSavedBuildById(buildId?: string | null): SavedBuild | undefined {
  if (!buildId) return undefined;
  return mockGarage.saved_builds.find((b) => b.id === buildId);
}

function stockToCustomizer(stock: StockVehicle): CustomizerVehicle {
  return {
    id: stock.id,
    display_name: stock.display_name,
    vehicle_type: stock.vehicle_type,
    body_style: stock.body_style,
    make: stock.make,
    model: stock.model,
    model_tag: stock.model_tag,
    source_type: "stock",
    editable_zones: stock.editable_zones,
    default_paints: {
      ...stock.default_paints,
      ...(stock.editable_zones.includes("window_tint") && !stock.default_paints.window_tint
        ? { window_tint: { hex: "#0F172A", finish: "gloss" } }
        : {}),
    },
    mount_anchors: stock.mount_anchors,
  };
}

function scanToCustomizer(scan: ScannedVehicle): CustomizerVehicle {
  const matchedStock = stockCatalog.vehicles.find(
    (v) => v.model_tag === scan.model_tag || v.body_style === scan.body_style
  );
  const basePaint: ZonePaint =
    scan.vehicle_type === "car"
      ? { hex: "#1E3A8A", finish: "metallic" }
      : { hex: "#334155", finish: "matte" };

  return {
    id: scan.id,
    display_name: scan.name,
    vehicle_type: scan.vehicle_type,
    body_style: scan.body_style,
    make: scan.detected_make,
    model: scan.detected_model,
    model_tag: scan.model_tag,
    source_type: "scan",
    editable_zones: ["unified_body"],
    default_paints: {
      unified_body: basePaint,
    },
    mount_anchors: matchedStock?.mount_anchors ?? {},
    quality_tier: scan.quality_tier,
    quality_badge: scan.quality_badge ?? "Clean Scan",
    confidence: scan.confidence,
  };
}

export function resolveCustomizerVehicle(
  id: string,
  sourceHint?: string | null
): CustomizerVehicle | null {
  if (sourceHint === "scan") {
    const scan = getScanById(id);
    if (scan) return scanToCustomizer(scan);
  }
  const stock = getStockVehicleById(id);
  if (stock) return stockToCustomizer(stock);

  const scan = getScanById(id);
  if (scan) return scanToCustomizer(scan);

  return null;
}

export function getCompatibleParts(vehicle: CustomizerVehicle): VehiclePart[] {
  return partsCatalog.parts.filter((part) => {
    if (part.vehicle_type !== vehicle.vehicle_type) return false;
    return (
      part.compatible_model_tags.includes(vehicle.model_tag) ||
      part.compatible_body_styles.includes(vehicle.body_style)
    );
  });
}

export function getCompatibleSlots(vehicle: CustomizerVehicle): string[] {
  const parts = getCompatibleParts(vehicle);
  const seen = new Set<string>();
  const slots: string[] = [];
  for (const part of parts) {
    if (!seen.has(part.slot_type)) {
      seen.add(part.slot_type);
      slots.push(part.slot_type);
    }
  }
  return slots;
}

export function getPartsForSlot(
  vehicle: CustomizerVehicle,
  slot: string
): VehiclePart[] {
  const matching = getCompatibleParts(vehicle).filter((p) => p.slot_type === slot);
  return matching.sort((a, b) => {
    const aExact = a.compatible_model_tags.includes(vehicle.model_tag) ? 0 : 1;
    const bExact = b.compatible_model_tags.includes(vehicle.model_tag) ? 0 : 1;
    return aExact - bExact;
  });
}

export function getPartById(id: string | undefined | null): VehiclePart | undefined {
  if (!id) return undefined;
  return partsCatalog.parts.find((p) => p.id === id);
}

export function getKitsForVehicle(vehicle: CustomizerVehicle): KitPreset[] {
  const byType = partsCatalog.kit_presets.filter(
    (kit) => kit.vehicle_type === vehicle.vehicle_type
  );
  return [...byType].sort((a, b) => {
    const aMatch = a.compatible_body_styles.includes(vehicle.body_style) ? 0 : 1;
    const bMatch = b.compatible_body_styles.includes(vehicle.body_style) ? 0 : 1;
    return aMatch - bMatch;
  });
}

export interface AiStylePreset {
  id: string;
  label: string;
  prompt: string;
  hex: string;
  finish: PaintFinish;
  accentHex: string;
  rimHex: string;
}

export function getAiStyleChips(vehicleType: VehicleType): AiStylePreset[] {
  if (vehicleType === "bike") {
    return [
      {
        id: "cyber_stealth",
        label: "Cyber Stealth",
        prompt: "Matte obsidian tank with electric cyan accents and smoked visor",
        hex: "#0F172A",
        finish: "matte",
        accentHex: "#06B6D4",
        rimHex: "#06B6D4",
      },
      {
        id: "gp_cobalt",
        label: "Track Cobalt",
        prompt: "Electric cobalt racing livery with metallic silver accents",
        hex: "#2563EB",
        finish: "metallic",
        accentHex: "#F8FAFC",
        rimHex: "#2563EB",
      },
      {
        id: "cafe_bronze",
        label: "Satin Cafe",
        prompt: "Warm bronze satin tank with matte black fenders and bar-end mirrors",
        hex: "#78350F",
        finish: "matte",
        accentHex: "#CA8A04",
        rimHex: "#18181B",
      },
    ];
  }
  return [
    {
      id: "stealth_nardo",
      label: "City Stealth",
      prompt: "Nardo grey matte body, black dual-tone roof and dark alloys",
      hex: "#64748B",
      finish: "matte",
      accentHex: "#0F172A",
      rimHex: "#0F172A",
    },
    {
      id: "track_aero",
      label: "Track Red",
      prompt: "Track red gloss with carbon hood, gunmetal rims and GT wing",
      hex: "#DC2626",
      finish: "gloss",
      accentHex: "#14171D",
      rimHex: "#334155",
    },
    {
      id: "midnight_emerald",
      label: "Midnight Spec",
      prompt: "Deep racing green metallic with champagne gold calipers",
      hex: "#065F46",
      finish: "metallic",
      accentHex: "#0F172A",
      rimHex: "#334155",
    },
  ];
}
