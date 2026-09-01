"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { assetService } from "@/services/assetService";
import { AssetResponse } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function AssetList({ reloadKey }: { reloadKey?: number }) {
  const [assets, setAssets] = useState<AssetResponse[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    /* eslint-disable react-hooks/set-state-in-effect */
    setLoading(true);
    assetService
      .list()
      .then(setAssets)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load assets."))
      .finally(() => setLoading(false));
    /* eslint-enable react-hooks/set-state-in-effect */
  }, [reloadKey]);

  return (
    <div>
      <ErrorBanner message={error} />
      {loading ? (
        <p className="text-slate-500">Loading...</p>
      ) : (
        <table className="w-full border-collapse text-sm">
          <thead>
            <tr className="border-b border-slate-200 text-left text-slate-500">
              <th className="py-2 pr-4">Asset tag</th>
              <th className="py-2 pr-4">Name</th>
              <th className="py-2 pr-4">Category</th>
              <th className="py-2 pr-4">Location</th>
              <th className="py-2 pr-4">Criticality</th>
              <th className="py-2 pr-4">Status</th>
            </tr>
          </thead>
          <tbody>
            {assets.map((a) => (
              <tr key={a.id} className="border-b border-slate-100 hover:bg-slate-50">
                <td className="py-2 pr-4">
                  <Link href={`/assets/${a.id}`} className="text-blue-700 hover:underline">
                    {a.assetTag}
                  </Link>
                </td>
                <td className="py-2 pr-4">{a.name}</td>
                <td className="py-2 pr-4">{a.categoryName ?? "-"}</td>
                <td className="py-2 pr-4">{a.locationName ?? "-"}</td>
                <td className="py-2 pr-4">
                  {a.criticality ? <StatusBadge status={a.criticality} /> : "-"}
                </td>
                <td className="py-2 pr-4">
                  <StatusBadge status={a.status} />
                </td>
              </tr>
            ))}
            {assets.length === 0 && (
              <tr>
                <td colSpan={6} className="py-6 text-center text-slate-400">
                  No assets found.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      )}
    </div>
  );
}
