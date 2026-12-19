export type VehicleType = "car" | "bike";

export type SourceType = "stock" | "scan";

export type PaintFinish = "gloss" | "matte" | "metallic" | "carbon";

export interface ZonePaint {
  hex: string;
  finish: PaintFinish;
}

export interface StockVehicle {
  id: string;
  display_name: string;
  vehicle_type: VehicleType;
  body_style: string;
  make: string;
  model: string;
  model_tag: string;
  glb_url: string;
  thumbnail_url: string;
  editable_zones: string[];
  default_paints: Record<string, ZonePaint>;
  mount_anchors: Record<string, [number, number, number]>;
}

export interface StockCatalog {
  version: string;
  vehicles: StockVehicle[];
}

export interface CuratedSwatch {
  name: string;
  hex: string;
}

export interface PartAnchor {
  pos: [number, number, number];
  scale: number;
}

export interface VehiclePart {
  id: string;
  slot_type: string;
  display_name: string;
  vehicle_type: VehicleType;
  compatible_model_tags: string[];
  compatible_body_styles: string[];
  glb_url: string;
  default_anchor: PartAnchor;
}

export interface KitPreset {
  id: string;
  display_name: string;
  vehicle_type: VehicleType;
  compatible_body_styles: string[];
  summary: string;
  zone_paints: Record<string, ZonePaint>;
  active_parts: Record<string, string>;
}

export interface PartsCatalog {
  version: string;
  curated_swatches: CuratedSwatch[];
  parts: VehiclePart[];
  kit_presets: KitPreset[];
}

export interface GarageUser {
  id: string;
  display_name: string;
  email: string;
  avatar_url: string;
}

export interface ScannedVehicle {
  id: string;
  name: string;
  vehicle_type: VehicleType;
  body_style: string;
  detected_make: string;
  detected_model: string;
  model_tag: string;
  confidence: number;
  status: "completed" | "processing" | "failed";
  progress_percent?: number;
  status_label?: string;
  quality_tier: "tier_2_clean" | "tier_3_partial" | "tier_4_failed" | null;
  quality_badge?: string;
  error_message?: string;
  fallback_stock_id?: string;
  glb_url: string | null;
  thumbnail_url: string;
  created_at: string;
}

export interface AnchorOverride {
  x: number;
  y: number;
  z: number;
  scale: number;
}

export interface SavedBuild {
  id: string;
  build_name: string;
  vehicle_id: string;
  source_type: SourceType;
  vehicle_type: VehicleType;
  primary_swatch: string;
  primary_finish: PaintFinish;
  active_kit_id: string | null;
  zone_paints: Record<string, ZonePaint>;
  active_parts: Record<string, string>;
  anchor_overrides?: Record<string, AnchorOverride>;
  thumbnail_url: string;
  updated_at: string;
}

export interface MockGarage {
  user: GarageUser;
  my_scans: ScannedVehicle[];
  saved_builds: SavedBuild[];
}

export interface CustomizerVehicle {
  id: string;
  display_name: string;
  vehicle_type: VehicleType;
  body_style: string;
  make: string;
  model: string;
  model_tag: string;
  source_type: SourceType;
  editable_zones: string[];
  default_paints: Record<string, ZonePaint>;
  mount_anchors: Record<string, [number, number, number]>;
  quality_tier?: ScannedVehicle["quality_tier"];
  quality_badge?: string;
  confidence?: number;
}

/* Bridge Contract Types (docs/BRIDGE_CONTRACT.md) */
export interface VehicleStudioInitPayload {
  authToken: string;
  userId: string;
  vehicleId: string;
  buildId?: string | null;
  sourceType: SourceType;
  safeAreaTop: number;
  safeAreaBottom: number;
  appVersion: string;
}

export interface AndroidBridgeInterface {
  onViewerReady: () => void;
  onDirtyStateChange: (isDirty: boolean) => void;
  onBackHandled: (handled: boolean) => void;
  onBuildSaved: (buildJson: string) => void;
  onRequestExport: (type: string, dataUrlOrJson: string) => void;
  onAuthExpired: () => void;
  onCheckForUpdates?: () => void;
  checkForUpdates?: () => void;
}

export interface VehicleStudioBridgeInterface {
  handleNativeBackPress: () => void;
  updateAuthToken: (newToken: string) => void;
}

declare global {
  interface Window {
    __VEHICLE_STUDIO_INIT__?: Partial<VehicleStudioInitPayload>;
    AndroidBridge?: Partial<AndroidBridgeInterface>;
    VehicleStudioBridge?: VehicleStudioBridgeInterface;
  }
}
