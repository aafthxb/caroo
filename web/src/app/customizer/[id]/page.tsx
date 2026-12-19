import React from "react";
import { notFound } from "next/navigation";
import {
  getSavedBuildById,
  resolveCustomizerVehicle,
} from "@/lib/mock-data";
import { CustomizerShell } from "@/components/customizer/CustomizerShell";

interface CustomizerPageProps {
  params: Promise<{ id: string }>;
  searchParams: Promise<{ buildId?: string; source?: string }>;
}

export default async function CustomizerPage({
  params,
  searchParams,
}: CustomizerPageProps) {
  const { id } = await params;
  const { buildId, source } = await searchParams;

  const vehicle = resolveCustomizerVehicle(id, source);
  if (!vehicle) {
    notFound();
  }

  const initialBuild = getSavedBuildById(buildId);

  return <CustomizerShell vehicle={vehicle} initialBuild={initialBuild} />;
}
