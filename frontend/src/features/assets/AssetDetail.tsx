"use client";

import { useEffect, useState } from "react";
import { assetService } from "@/services/assetService";
import { AssetMeterResponse, AssetResponse } from "@/types/api";
import { ErrorBanner } from "@/components/ErrorBanner";
import { StatusBadge } from "@/components/StatusBadge";
import { ApiError } from "@/utils/apiError";
import { useAuth } from "@/hooks/useAuth";
import { MeterCard } from "./MeterCard";

export function AssetDetail({ assetId }: { assetId: number }) {
  const [asset, setAsset] = useState<AssetResponse | null>(null);
  const [meters, setMeters] = useState<AssetMeterResponse[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [showAddMeter, setShowAddMeter] = useState(false);
  const [meterName, setMeterName] = useState("");
  const [meterUnit, setMeterUnit] = useState("");
  const [meterType, setMeterType] = useState("CUMULATIVE");
  const [submitting, setSubmitting] = useState(false);
  const { hasPermission } = useAuth();

  function loadAsset() {
    assetService.get(assetId).then(setAsset).catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load asset."));
  }
  function loadMeters() {
    assetService.listMeters(assetId).then(setMeters).catch(() => setMeters([]));
  }

  useEffect(() => {
    loadAsset();
    loadMeters();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [assetId]);

  async function onAddMeter(e: React.FormEvent) {
    e.preventDefault();
    if (!meterName.trim()) {
      setError("Meter name is required.");
      return;
    }
    setError(null);
    setSubmitting(true);
    try {
      await assetService.createMeter(assetId, {
        name: meterName,
        unit: meterUnit || undefined,
        meterType: meterType || undefined,
      });
      setMeterName("");
      setMeterUnit("");
      setShowAddMeter(false);
      loadMeters();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to add meter.");
    } finally {
      setSubmitting(false);
    }
  }

  if (!asset) {
    return error ? <ErrorBanner message={error} /> : <p className="text-slate-500">Loading...</p>;
  }

  return (
    <div className="max-w-3xl">
      <ErrorBanner message={error} />
      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-xl font-semibold">
          {asset.assetTag} &middot; {asset.name}
        </h2>
        <StatusBadge status={asset.status} />
      </div>

      <dl className="mb-6 grid grid-cols-2 gap-2 text-sm">
        <dt className="text-slate-500">Category</dt>
        <dd>{asset.categoryName ?? "-"}</dd>
        <dt className="text-slate-500">Location</dt>
        <dd>{asset.locationName ?? "-"}</dd>
        <dt className="text-slate-500">Criticality</dt>
        <dd>{asset.criticality ? <StatusBadge status={asset.criticality} /> : "-"}</dd>
        <dt className="text-slate-500">Manufacturer / Model</dt>
        <dd>
          {asset.manufacturer ?? "-"} {asset.model ?? ""}
        </dd>
        <dt className="text-slate-500">Serial number</dt>
        <dd>{asset.serialNumber ?? "-"}</dd>
        <dt className="text-slate-500">Install date</dt>
        <dd>{asset.installDate ?? "-"}</dd>
      </dl>

      <div className="mb-3 flex items-center justify-between">
        <h3 className="text-sm font-semibold text-slate-700">Meters</h3>
        {hasPermission("ASSET_MANAGE") && (
          <button
            type="button"
            onClick={() => setShowAddMeter((v) => !v)}
            className="text-sm text-blue-700 hover:underline"
          >
            {showAddMeter ? "Cancel" : "+ Add meter"}
          </button>
        )}
      </div>

      {showAddMeter && (
        <form onSubmit={onAddMeter} className="mb-4 rounded-md border border-slate-200 bg-white p-3">
          <div className="mb-2 grid grid-cols-3 gap-2">
            <input
              className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
              placeholder="Name (e.g. Run hours)"
              value={meterName}
              onChange={(e) => setMeterName(e.target.value)}
            />
            <input
              className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
              placeholder="Unit (e.g. HOURS)"
              value={meterUnit}
              onChange={(e) => setMeterUnit(e.target.value)}
            />
            <select
              className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
              value={meterType}
              onChange={(e) => setMeterType(e.target.value)}
            >
              <option value="CUMULATIVE">CUMULATIVE</option>
              <option value="GAUGE">GAUGE</option>
            </select>
          </div>
          <button
            type="submit"
            disabled={submitting}
            className="rounded-md bg-slate-900 px-3 py-1.5 text-sm text-white disabled:opacity-50"
          >
            {submitting ? "Adding..." : "Add meter"}
          </button>
        </form>
      )}

      <div className="flex flex-col gap-3">
        {meters.map((m) => (
          <MeterCard key={m.id} meter={m} onReadingRecorded={loadMeters} />
        ))}
        {meters.length === 0 && <p className="text-sm text-slate-400">No meters set up for this asset yet.</p>}
      </div>
    </div>
  );
}
