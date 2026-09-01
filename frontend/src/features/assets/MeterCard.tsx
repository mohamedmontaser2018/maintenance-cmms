"use client";

import { useState } from "react";
import Link from "next/link";
import { meterReadingService } from "@/services/assetService";
import { AssetMeterResponse, MeterReadingResponse } from "@/types/api";
import { ApiError } from "@/utils/apiError";
import { ErrorBanner } from "@/components/ErrorBanner";
import { useAuth } from "@/hooks/useAuth";

export function MeterCard({ meter, onReadingRecorded }: { meter: AssetMeterResponse; onReadingRecorded: () => void }) {
  const [readingValue, setReadingValue] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<{ message: string; workOrderId: number } | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [history, setHistory] = useState<MeterReadingResponse[] | null>(null);
  const [showHistory, setShowHistory] = useState(false);
  const { hasAnyPermission } = useAuth();

  async function loadHistory() {
    try {
      const readings = await meterReadingService.list(meter.id);
      setHistory(readings);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to load reading history.");
    }
  }

  async function toggleHistory() {
    if (!showHistory) await loadHistory();
    setShowHistory((v) => !v);
  }

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    const value = Number(readingValue);
    if (!readingValue || Number.isNaN(value)) {
      setError("Enter a numeric reading value.");
      return;
    }
    setError(null);
    setNotice(null);
    setSubmitting(true);
    try {
      const reading = await meterReadingService.record(meter.id, { readingValue: value });
      setReadingValue("");
      onReadingRecorded();
      if (showHistory) await loadHistory();
      if (reading.generatedWorkOrderId) {
        setNotice({
          message: `PM threshold crossed - work order auto-generated.`,
          workOrderId: reading.generatedWorkOrderId,
        });
      }
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to record reading.");
    } finally {
      setSubmitting(false);
    }
  }

  const canRecord = hasAnyPermission(["ASSET_MANAGE", "WORK_ORDER_EXECUTE"]);

  return (
    <div className="rounded-md border border-slate-200 p-4">
      <div className="mb-2 flex items-center justify-between">
        <div>
          <p className="font-medium text-slate-900">{meter.name}</p>
          <p className="text-xs text-slate-500">
            {meter.meterType ?? "-"} &middot; unit: {meter.unit ?? "-"}
          </p>
        </div>
        <p className="text-sm text-slate-600">
          Current: <span className="font-semibold">{meter.currentReading ?? "-"}</span>
        </p>
      </div>

      <ErrorBanner message={error} />
      {notice && (
        <div className="mb-3 rounded-md border border-emerald-200 bg-emerald-50 px-3 py-2 text-sm text-emerald-800">
          {notice.message}{" "}
          <Link href={`/work-orders/${notice.workOrderId}`} className="font-medium underline">
            View work order
          </Link>
        </div>
      )}

      {canRecord && (
        <form onSubmit={onSubmit} className="mb-2 flex items-center gap-2">
          <input
            className="w-40 rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            placeholder="New reading"
            value={readingValue}
            onChange={(e) => setReadingValue(e.target.value)}
          />
          <button
            type="submit"
            disabled={submitting}
            className="rounded-md bg-slate-900 px-3 py-1.5 text-sm text-white disabled:opacity-50"
          >
            {submitting ? "Recording..." : "Record reading"}
          </button>
        </form>
      )}

      <button type="button" onClick={toggleHistory} className="text-xs text-blue-700 hover:underline">
        {showHistory ? "Hide history" : "View reading history"}
      </button>

      {showHistory && history && (
        <table className="mt-2 w-full border-collapse text-xs">
          <thead>
            <tr className="border-b border-slate-200 text-left text-slate-500">
              <th className="py-1 pr-3">Date</th>
              <th className="py-1 pr-3">Value</th>
              <th className="py-1 pr-3">Source</th>
              <th className="py-1 pr-3">Triggered WO</th>
            </tr>
          </thead>
          <tbody>
            {history.map((r) => (
              <tr key={r.id} className="border-b border-slate-100">
                <td className="py-1 pr-3">{new Date(r.readingDate).toLocaleString()}</td>
                <td className="py-1 pr-3">{r.readingValue}</td>
                <td className="py-1 pr-3">{r.source}</td>
                <td className="py-1 pr-3">
                  {r.generatedWorkOrderId ? (
                    <Link href={`/work-orders/${r.generatedWorkOrderId}`} className="text-blue-700 hover:underline">
                      #{r.generatedWorkOrderId}
                    </Link>
                  ) : (
                    "-"
                  )}
                </td>
              </tr>
            ))}
            {history.length === 0 && (
              <tr>
                <td colSpan={4} className="py-3 text-center text-slate-400">
                  No readings recorded yet.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      )}
    </div>
  );
}
