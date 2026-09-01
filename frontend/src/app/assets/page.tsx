"use client";

import { useState } from "react";
import { RequireAuth } from "@/components/RequireAuth";
import { AssetList } from "@/features/assets/AssetList";
import { AssetCreateForm } from "@/features/assets/AssetCreateForm";
import { useAuth } from "@/hooks/useAuth";

export default function AssetsPage() {
  const [showCreate, setShowCreate] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);
  const { hasPermission } = useAuth();

  return (
    <RequireAuth>
      <div className="mb-4 flex items-center justify-between">
        <h1 className="text-xl font-semibold">Assets</h1>
        {hasPermission("ASSET_MANAGE") && (
          <button
            onClick={() => setShowCreate((v) => !v)}
            className="rounded-md bg-slate-900 px-3 py-1.5 text-sm text-white"
          >
            {showCreate ? "Close" : "New asset"}
          </button>
        )}
      </div>
      {showCreate && (
        <div className="mb-8">
          <AssetCreateForm onCreated={() => setReloadKey((k) => k + 1)} />
        </div>
      )}
      <AssetList reloadKey={reloadKey} />
    </RequireAuth>
  );
}
