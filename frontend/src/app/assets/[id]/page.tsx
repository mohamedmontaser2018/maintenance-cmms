"use client";

import { use } from "react";
import { RequireAuth } from "@/components/RequireAuth";
import { AssetDetail } from "@/features/assets/AssetDetail";

export default function AssetDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  return (
    <RequireAuth>
      <AssetDetail assetId={Number(id)} />
    </RequireAuth>
  );
}
