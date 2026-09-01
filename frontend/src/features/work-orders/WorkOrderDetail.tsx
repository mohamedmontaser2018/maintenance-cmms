"use client";

import { useEffect, useState } from "react";
import { workOrderService } from "@/services/workOrderService";
import { userService } from "@/services/userService";
import { MaterialResponse, ResourceResponse, UserResponse, WorkOrderResponse } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { SourceBadge } from "@/components/SourceBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";
import { useAuth } from "@/hooks/useAuth";

export function WorkOrderDetail({ workOrderId }: { workOrderId: number }) {
  const [wo, setWo] = useState<WorkOrderResponse | null>(null);
  const [materials, setMaterials] = useState<MaterialResponse[]>([]);
  const [resources, setResources] = useState<ResourceResponse[]>([]);
  const [users, setUsers] = useState<UserResponse[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const { hasPermission } = useAuth();

  // PATCH form state
  const [patchStatus, setPatchStatus] = useState("");
  const [patchPriority, setPatchPriority] = useState("");
  const [patchAssignedTo, setPatchAssignedTo] = useState(0);
  const [patchScheduledDate, setPatchScheduledDate] = useState("");

  // Complete form state
  const [completionNotes, setCompletionNotes] = useState("");

  // Material form state
  const [materialDesc, setMaterialDesc] = useState("");
  const [materialQty, setMaterialQty] = useState("");
  const [materialCost, setMaterialCost] = useState("");

  // Resource form state
  const [resourceTech, setResourceTech] = useState(0);
  const [resourceHours, setResourceHours] = useState("");
  const [resourceRate, setResourceRate] = useState("");
  const [resourceDate, setResourceDate] = useState("");

  function loadAll() {
    workOrderService.get(workOrderId).then((data) => {
      setWo(data);
      setPatchStatus(data.status);
      setPatchPriority(data.priority);
      setPatchAssignedTo(data.assignedTo ?? 0);
      setPatchScheduledDate(data.scheduledDate ?? "");
    }).catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load work order."));
    workOrderService.listMaterials(workOrderId).then(setMaterials).catch(() => setMaterials([]));
    workOrderService.listResources(workOrderId).then(setResources).catch(() => setResources([]));
  }

  useEffect(() => {
    loadAll();
    userService.list().then(setUsers).catch(() => setUsers([]));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [workOrderId]);

  async function onPatch(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const updated = await workOrderService.update(workOrderId, {
        status: patchStatus || undefined,
        priority: patchPriority || undefined,
        assignedTo: patchAssignedTo || undefined,
        scheduledDate: patchScheduledDate || undefined,
      });
      setWo(updated);
      setNotice("Work order updated.");
    } catch (e) {
      // A 409 here is an optimistic lock conflict - the record changed
      // under us (e.g. mobile sync updated it). Surface it verbatim.
      setError(e instanceof ApiError ? e.message : "Failed to update work order.");
    } finally {
      setBusy(false);
    }
  }

  async function onComplete(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      const updated = await workOrderService.complete(workOrderId, completionNotes);
      setWo(updated);
      setNotice("Work order marked complete.");
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to complete work order.");
    } finally {
      setBusy(false);
    }
  }

  async function onAddMaterial(e: React.FormEvent) {
    e.preventDefault();
    if (!materialDesc.trim() || !materialQty) {
      setError("Item description and quantity are required.");
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await workOrderService.addMaterial(workOrderId, {
        itemDescription: materialDesc,
        quantity: Number(materialQty),
        unitCost: materialCost ? Number(materialCost) : undefined,
      });
      setMaterialDesc("");
      setMaterialQty("");
      setMaterialCost("");
      workOrderService.listMaterials(workOrderId).then(setMaterials);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to add material.");
    } finally {
      setBusy(false);
    }
  }

  async function onAddResource(e: React.FormEvent) {
    e.preventDefault();
    if (!resourceTech || !resourceHours || !resourceDate) {
      setError("Technician, labor hours, and work date are required.");
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await workOrderService.addResource(workOrderId, {
        technicianId: resourceTech,
        laborHours: Number(resourceHours),
        hourlyRate: resourceRate ? Number(resourceRate) : undefined,
        workDate: resourceDate,
      });
      setResourceTech(0);
      setResourceHours("");
      setResourceRate("");
      setResourceDate("");
      workOrderService.listResources(workOrderId).then(setResources);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to add resource.");
    } finally {
      setBusy(false);
    }
  }

  if (!wo) {
    return error ? <ErrorBanner message={error} /> : <p className="text-slate-500">Loading...</p>;
  }

  const canManage = hasPermission("WORK_ORDER_MANAGE");
  const canExecute = hasPermission("WORK_ORDER_EXECUTE");
  const isClosed = wo.status === "COMPLETED" || wo.status === "CANCELLED";

  return (
    <div className="max-w-3xl">
      <ErrorBanner message={error} />
      {notice && (
        <div className="mb-4 rounded-md border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
          {notice}
        </div>
      )}

      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-xl font-semibold">{wo.woNumber}</h2>
        <div className="flex items-center gap-2">
          <StatusBadge status={wo.priority} />
          <StatusBadge status={wo.status} />
        </div>
      </div>

      <dl className="mb-6 grid grid-cols-2 gap-2 text-sm">
        <dt className="text-slate-500">Asset</dt>
        <dd>{wo.assetTag}</dd>
        <dt className="text-slate-500">Type</dt>
        <dd>{wo.type}</dd>
        <dt className="text-slate-500">Assigned to</dt>
        <dd>{wo.assignedToUsername ?? "Unassigned"}</dd>
        <dt className="text-slate-500">Scheduled / Due</dt>
        <dd>
          {wo.scheduledDate ?? "-"} / {wo.dueDate ?? "-"}
        </dd>
        <dt className="text-slate-500">Description</dt>
        <dd>{wo.description ?? "-"}</dd>
        {wo.completionNotes && (
          <>
            <dt className="text-slate-500">Completion notes</dt>
            <dd>{wo.completionNotes}</dd>
          </>
        )}
      </dl>

      {canManage && (
        <form onSubmit={onPatch} className="mb-6 rounded-md border border-slate-200 bg-white p-4">
          <h3 className="mb-3 text-sm font-semibold text-slate-800">Dispatcher edit</h3>
          <div className="mb-3 grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-sm text-slate-700">Status</label>
              <select
                className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
                value={patchStatus}
                onChange={(e) => setPatchStatus(e.target.value)}
              >
                {["OPEN", "ASSIGNED", "IN_PROGRESS", "ON_HOLD", "COMPLETED", "CANCELLED"].map((s) => (
                  <option key={s} value={s}>
                    {s.replaceAll("_", " ")}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-1 block text-sm text-slate-700">Priority</label>
              <select
                className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
                value={patchPriority}
                onChange={(e) => setPatchPriority(e.target.value)}
              >
                {["LOW", "MEDIUM", "HIGH", "URGENT"].map((p) => (
                  <option key={p} value={p}>
                    {p}
                  </option>
                ))}
              </select>
            </div>
          </div>
          <div className="mb-3 grid grid-cols-2 gap-3">
            <div>
              <label className="mb-1 block text-sm text-slate-700">Reassign to</label>
              <select
                className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
                value={patchAssignedTo}
                onChange={(e) => setPatchAssignedTo(Number(e.target.value))}
              >
                <option value={0}>Unassigned</option>
                {users.map((u) => (
                  <option key={u.id} value={u.id}>
                    {u.fullName || u.username}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-1 block text-sm text-slate-700">Scheduled date</label>
              <input
                type="date"
                className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
                value={patchScheduledDate}
                onChange={(e) => setPatchScheduledDate(e.target.value)}
              />
            </div>
          </div>
          <button
            type="submit"
            disabled={busy}
            className="rounded-md bg-slate-900 px-4 py-2 text-sm text-white disabled:opacity-50"
          >
            Save changes
          </button>
        </form>
      )}

      {canExecute && !isClosed && (
        <form onSubmit={onComplete} className="mb-6 rounded-md border border-slate-200 bg-white p-4">
          <h3 className="mb-3 text-sm font-semibold text-slate-800">Complete work order</h3>
          <textarea
            className="mb-3 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            placeholder="Completion notes"
            rows={2}
            value={completionNotes}
            onChange={(e) => setCompletionNotes(e.target.value)}
          />
          <button
            type="submit"
            disabled={busy}
            className="rounded-md bg-emerald-700 px-4 py-2 text-sm text-white disabled:opacity-50"
          >
            Mark completed
          </button>
        </form>
      )}

      <h3 className="mb-2 text-sm font-semibold text-slate-700">Materials</h3>
      <table className="mb-3 w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">Item</th>
            <th className="py-2 pr-4">Qty</th>
            <th className="py-2 pr-4">Unit cost</th>
            <th className="py-2 pr-4">Source</th>
          </tr>
        </thead>
        <tbody>
          {materials.map((m) => (
            <tr key={m.id} className="border-b border-slate-100">
              <td className="py-2 pr-4">{m.itemDescription}</td>
              <td className="py-2 pr-4">{m.quantity}</td>
              <td className="py-2 pr-4">{m.unitCost}</td>
              <td className="py-2 pr-4">
                <SourceBadge source={m.source} />
              </td>
            </tr>
          ))}
          {materials.length === 0 && (
            <tr>
              <td colSpan={4} className="py-4 text-center text-slate-400">
                No materials logged yet.
              </td>
            </tr>
          )}
        </tbody>
      </table>
      {canExecute && (
        <form onSubmit={onAddMaterial} className="mb-6 flex flex-wrap items-end gap-2">
          <input
            className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            placeholder="Item description"
            value={materialDesc}
            onChange={(e) => setMaterialDesc(e.target.value)}
          />
          <input
            className="w-24 rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            placeholder="Qty"
            value={materialQty}
            onChange={(e) => setMaterialQty(e.target.value)}
          />
          <input
            className="w-28 rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            placeholder="Unit cost"
            value={materialCost}
            onChange={(e) => setMaterialCost(e.target.value)}
          />
          <button type="submit" disabled={busy} className="rounded-md bg-slate-900 px-3 py-1.5 text-sm text-white disabled:opacity-50">
            Add material
          </button>
        </form>
      )}

      <h3 className="mb-2 text-sm font-semibold text-slate-700">Labor resources</h3>
      <table className="mb-3 w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">Technician</th>
            <th className="py-2 pr-4">Hours</th>
            <th className="py-2 pr-4">Rate</th>
            <th className="py-2 pr-4">Work date</th>
            <th className="py-2 pr-4">Source</th>
          </tr>
        </thead>
        <tbody>
          {resources.map((r) => (
            <tr key={r.id} className="border-b border-slate-100">
              <td className="py-2 pr-4">
                {users.find((u) => u.id === r.technicianId)?.fullName ?? `User #${r.technicianId}`}
              </td>
              <td className="py-2 pr-4">{r.laborHours}</td>
              <td className="py-2 pr-4">{r.hourlyRate}</td>
              <td className="py-2 pr-4">{r.workDate}</td>
              <td className="py-2 pr-4">
                <SourceBadge source={r.source} />
              </td>
            </tr>
          ))}
          {resources.length === 0 && (
            <tr>
              <td colSpan={5} className="py-4 text-center text-slate-400">
                No labor logged yet.
              </td>
            </tr>
          )}
        </tbody>
      </table>
      {canExecute && (
        <form onSubmit={onAddResource} className="flex flex-wrap items-end gap-2">
          <select
            className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={resourceTech}
            onChange={(e) => setResourceTech(Number(e.target.value))}
          >
            <option value={0}>Technician...</option>
            {users.map((u) => (
              <option key={u.id} value={u.id}>
                {u.fullName || u.username}
              </option>
            ))}
          </select>
          <input
            className="w-24 rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            placeholder="Hours"
            value={resourceHours}
            onChange={(e) => setResourceHours(e.target.value)}
          />
          <input
            className="w-24 rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            placeholder="Rate"
            value={resourceRate}
            onChange={(e) => setResourceRate(e.target.value)}
          />
          <input
            type="date"
            className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={resourceDate}
            onChange={(e) => setResourceDate(e.target.value)}
          />
          <button type="submit" disabled={busy} className="rounded-md bg-slate-900 px-3 py-1.5 text-sm text-white disabled:opacity-50">
            Add labor
          </button>
        </form>
      )}
    </div>
  );
}
