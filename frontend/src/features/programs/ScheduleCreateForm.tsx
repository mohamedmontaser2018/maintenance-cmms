"use client";

import { useEffect, useState } from "react";
import { programService, scheduleService } from "@/services/programService";
import { assetService } from "@/services/assetService";
import { AssetMeterResponse, AssetResponse, MaintenanceProgramResponse } from "@/types/api";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function ScheduleCreateForm({ onCreated }: { onCreated: () => void }) {
  const [programs, setPrograms] = useState<MaintenanceProgramResponse[]>([]);
  const [assets, setAssets] = useState<AssetResponse[]>([]);
  const [meters, setMeters] = useState<AssetMeterResponse[]>([]);

  const [programId, setProgramId] = useState(0);
  const [assetId, setAssetId] = useState(0);
  const [name, setName] = useState("");
  const [triggerType, setTriggerType] = useState<"CALENDAR" | "METER">("CALENDAR");
  const [calendarIntervalDays, setCalendarIntervalDays] = useState("90");
  const [nextDueDate, setNextDueDate] = useState("");
  const [meterId, setMeterId] = useState(0);
  const [meterThresholdValue, setMeterThresholdValue] = useState("500");
  const [workOrderNotes, setWorkOrderNotes] = useState("");

  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    programService.list().then(setPrograms).catch(() => setPrograms([]));
    assetService.list().then(setAssets).catch(() => setAssets([]));
  }, []);

  useEffect(() => {
    // Reset the meter selection whenever the chosen asset changes (its
    // meter list is asset-scoped) - a standard "synchronize with a changed
    // dependency" effect, not a derived-state anti-pattern.
    /* eslint-disable react-hooks/set-state-in-effect */
    if (assetId) {
      assetService.listMeters(assetId).then(setMeters).catch(() => setMeters([]));
    } else {
      setMeters([]);
    }
    setMeterId(0);
    /* eslint-enable react-hooks/set-state-in-effect */
  }, [assetId]);

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!programId || !assetId || !name.trim()) {
      setError("Program, asset and schedule name are required.");
      return;
    }
    if (triggerType === "CALENDAR" && !calendarIntervalDays) {
      setError("Calendar interval (days) is required for a calendar trigger.");
      return;
    }
    if (triggerType === "METER" && (!meterId || !meterThresholdValue)) {
      setError("Meter and threshold value are required for a meter trigger.");
      return;
    }
    setError(null);
    setSubmitting(true);
    try {
      await scheduleService.create({
        programId,
        assetId,
        name,
        triggerType,
        calendarIntervalDays: triggerType === "CALENDAR" ? Number(calendarIntervalDays) : null,
        nextDueDate: triggerType === "CALENDAR" ? nextDueDate || null : null,
        meterId: triggerType === "METER" ? meterId : null,
        meterThresholdValue: triggerType === "METER" ? Number(meterThresholdValue) : null,
        workOrderNotes: workOrderNotes || undefined,
      });
      setName("");
      setWorkOrderNotes("");
      onCreated();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to create schedule.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={onSubmit} className="max-w-xl rounded-lg border border-slate-200 bg-white p-4">
      <ErrorBanner message={error} />
      <div className="mb-3 grid grid-cols-2 gap-3">
        <select
          className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
          value={programId}
          onChange={(e) => setProgramId(Number(e.target.value))}
        >
          <option value={0}>Select program...</option>
          {programs.map((p) => (
            <option key={p.id} value={p.id}>
              {p.name}
            </option>
          ))}
        </select>
        <select
          className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
          value={assetId}
          onChange={(e) => setAssetId(Number(e.target.value))}
        >
          <option value={0}>Select asset...</option>
          {assets.map((a) => (
            <option key={a.id} value={a.id}>
              {a.assetTag} - {a.name}
            </option>
          ))}
        </select>
      </div>

      <input
        className="mb-3 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
        placeholder="Schedule name (e.g. Quarterly lubrication)"
        value={name}
        onChange={(e) => setName(e.target.value)}
      />

      <div className="mb-3">
        <label className="mb-1 block text-sm font-medium text-slate-700">Trigger type</label>
        <div className="flex gap-2">
          {(["CALENDAR", "METER"] as const).map((t) => (
            <button
              key={t}
              type="button"
              onClick={() => setTriggerType(t)}
              className={`rounded-md px-3 py-1.5 text-sm ${
                triggerType === t ? "bg-slate-900 text-white" : "bg-slate-100 text-slate-700 hover:bg-slate-200"
              }`}
            >
              {t === "CALENDAR" ? "Calendar interval" : "Meter threshold"}
            </button>
          ))}
        </div>
      </div>

      {triggerType === "CALENDAR" ? (
        <div className="mb-3 grid grid-cols-2 gap-3">
          <div>
            <label className="mb-1 block text-sm text-slate-700">Interval (days)</label>
            <input
              className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
              value={calendarIntervalDays}
              onChange={(e) => setCalendarIntervalDays(e.target.value)}
            />
          </div>
          <div>
            <label className="mb-1 block text-sm text-slate-700">Next due date</label>
            <input
              type="date"
              className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
              value={nextDueDate}
              onChange={(e) => setNextDueDate(e.target.value)}
            />
          </div>
        </div>
      ) : (
        <div className="mb-3 grid grid-cols-2 gap-3">
          <div>
            <label className="mb-1 block text-sm text-slate-700">Meter</label>
            <select
              className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
              value={meterId}
              onChange={(e) => setMeterId(Number(e.target.value))}
              disabled={!assetId}
            >
              <option value={0}>{assetId ? "Select meter..." : "Select an asset first"}</option>
              {meters.map((m) => (
                <option key={m.id} value={m.id}>
                  {m.name} ({m.unit ?? "unit"})
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="mb-1 block text-sm text-slate-700">Threshold value</label>
            <input
              className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
              value={meterThresholdValue}
              onChange={(e) => setMeterThresholdValue(e.target.value)}
            />
          </div>
        </div>
      )}

      <textarea
        className="mb-4 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
        placeholder="Work order notes (optional)"
        rows={2}
        value={workOrderNotes}
        onChange={(e) => setWorkOrderNotes(e.target.value)}
      />

      <button
        type="submit"
        disabled={submitting}
        className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
      >
        {submitting ? "Creating..." : "Create schedule"}
      </button>
    </form>
  );
}
