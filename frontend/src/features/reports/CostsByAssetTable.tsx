"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { reportingService } from "@/services/reportingService";
import { CostByAssetResponse } from "@/types/api";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

function money(n: number) {
  return n.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

export function CostsByAssetTable() {
  const [rows, setRows] = useState<CostByAssetResponse[] | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    reportingService
      .costsByAsset()
      .then(setRows)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load report."));
  }, []);

  const totals = (rows ?? []).reduce(
    (acc, r) => ({
      labor: acc.labor + r.laborCost,
      material: acc.material + r.materialCost,
      other: acc.other + r.otherCost,
      total: acc.total + r.totalCost,
      count: acc.count + r.workOrderCount,
    }),
    { labor: 0, material: 0, other: 0, total: 0, count: 0 }
  );

  return (
    <div>
      <ErrorBanner message={error} />
      {rows === null ? (
        <p className="text-slate-500">Loading...</p>
      ) : (
        <table className="w-full border-collapse text-sm">
          <thead>
            <tr className="border-b border-slate-200 text-left text-slate-500">
              <th className="py-2 pr-4">Asset</th>
              <th className="py-2 pr-4 text-right">Labor cost</th>
              <th className="py-2 pr-4 text-right">Material cost</th>
              <th className="py-2 pr-4 text-right">Other cost</th>
              <th className="py-2 pr-4 text-right">Total cost</th>
              <th className="py-2 pr-4 text-right">Work orders</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((r) => (
              <tr key={r.assetId} className="border-b border-slate-100 hover:bg-slate-50">
                <td className="py-2 pr-4">
                  <Link href={`/assets/${r.assetId}`} className="text-blue-700 hover:underline">
                    {r.assetTag}
                  </Link>
                </td>
                <td className="py-2 pr-4 text-right">{money(r.laborCost)}</td>
                <td className="py-2 pr-4 text-right">{money(r.materialCost)}</td>
                <td className="py-2 pr-4 text-right">{money(r.otherCost)}</td>
                <td className="py-2 pr-4 text-right font-medium">{money(r.totalCost)}</td>
                <td className="py-2 pr-4 text-right">{r.workOrderCount}</td>
              </tr>
            ))}
            {rows.length === 0 && (
              <tr>
                <td colSpan={6} className="py-6 text-center text-slate-400">
                  No cost data yet.
                </td>
              </tr>
            )}
            {rows.length > 0 && (
              <tr className="border-t-2 border-slate-300 font-semibold">
                <td className="py-2 pr-4">Total</td>
                <td className="py-2 pr-4 text-right">{money(totals.labor)}</td>
                <td className="py-2 pr-4 text-right">{money(totals.material)}</td>
                <td className="py-2 pr-4 text-right">{money(totals.other)}</td>
                <td className="py-2 pr-4 text-right">{money(totals.total)}</td>
                <td className="py-2 pr-4 text-right">{totals.count}</td>
              </tr>
            )}
          </tbody>
        </table>
      )}
    </div>
  );
}
