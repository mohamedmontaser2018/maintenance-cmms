"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { workOrderService } from "@/services/workOrderService";
import { assetService } from "@/services/assetService";
import { userService } from "@/services/userService";
import { AssetResponse, UserResponse } from "@/types/api";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function WorkOrderCreateForm({ onCreated }: { onCreated?: () => void }) {
  const [assets, setAssets] = useState<AssetResponse[]>([]);
  const [users, setUsers] = useState<UserResponse[]>([]);

  const [assetId, setAssetId] = useState(0);
  const [type, setType] = useState("CORRECTIVE");
  const [priority, setPriority] = useState("MEDIUM");
  const [assignedTo, setAssignedTo] = useState(0);
  const [scheduledDate, setScheduledDate] = useState("");
  const [dueDate, setDueDate] = useState("");
  const [description, setDescription] = useState("");

  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const router = useRouter();

  useEffect(() => {
    assetService.list().then(setAssets).catch(() => setAssets([]));
    userService.list().then(setUsers).catch(() => setUsers([]));
  }, []);

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!assetId) {
      setError("Select an asset.");
      return;
    }
    setError(null);
    setSubmitting(true);
    try {
      const created = await workOrderService.create({
        assetId,
        type,
        priority,
        assignedTo: assignedTo || null,
        scheduledDate: scheduledDate || null,
        dueDate: dueDate || null,
        description: description || undefined,
      });
      setDescription("");
      onCreated?.();
      router.push(`/work-orders/${created.id}`);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to create work order.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={onSubmit} className="max-w-2xl rounded-lg border border-slate-200 bg-white p-4">
      <ErrorBanner message={error} />
      <div className="mb-3 grid grid-cols-2 gap-3">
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
        <select
          className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
          value={assignedTo}
          onChange={(e) => setAssignedTo(Number(e.target.value))}
        >
          <option value={0}>Unassigned</option>
          {users.map((u) => (
            <option key={u.id} value={u.id}>
              {u.fullName || u.username}
            </option>
          ))}
        </select>
      </div>

      <div className="mb-3 grid grid-cols-2 gap-3">
        <select
          className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
          value={type}
          onChange={(e) => setType(e.target.value)}
        >
          <option value="CORRECTIVE">Corrective</option>
          <option value="PREVENTIVE">Preventive</option>
          <option value="INSPECTION">Inspection</option>
        </select>
        <select
          className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
          value={priority}
          onChange={(e) => setPriority(e.target.value)}
        >
          <option value="LOW">Low</option>
          <option value="MEDIUM">Medium</option>
          <option value="HIGH">High</option>
          <option value="URGENT">Urgent</option>
        </select>
      </div>

      <div className="mb-3 grid grid-cols-2 gap-3">
        <div>
          <label className="mb-1 block text-sm text-slate-700">Scheduled date</label>
          <input
            type="date"
            className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={scheduledDate}
            onChange={(e) => setScheduledDate(e.target.value)}
          />
        </div>
        <div>
          <label className="mb-1 block text-sm text-slate-700">Due date</label>
          <input
            type="date"
            className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={dueDate}
            onChange={(e) => setDueDate(e.target.value)}
          />
        </div>
      </div>

      <textarea
        className="mb-4 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
        placeholder="Description"
        rows={3}
        value={description}
        onChange={(e) => setDescription(e.target.value)}
      />

      <button
        type="submit"
        disabled={submitting}
        className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
      >
        {submitting ? "Creating..." : "Create work order"}
      </button>
    </form>
  );
}
