"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import {
  assetCategoryService,
  assetLocationService,
  assetService,
} from "@/services/assetService";
import { AssetCategoryResponse, AssetLocationResponse } from "@/types/api";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function AssetCreateForm({ onCreated }: { onCreated?: () => void }) {
  const [categories, setCategories] = useState<AssetCategoryResponse[]>([]);
  const [locations, setLocations] = useState<AssetLocationResponse[]>([]);

  const [assetTag, setAssetTag] = useState("");
  const [name, setName] = useState("");
  const [categoryId, setCategoryId] = useState(0);
  const [locationId, setLocationId] = useState(0);
  const [criticality, setCriticality] = useState("MEDIUM");
  const [manufacturer, setManufacturer] = useState("");
  const [model, setModel] = useState("");
  const [serialNumber, setSerialNumber] = useState("");
  const [installDate, setInstallDate] = useState("");

  const [showNewCategory, setShowNewCategory] = useState(false);
  const [newCategoryName, setNewCategoryName] = useState("");
  const [newCategoryDesc, setNewCategoryDesc] = useState("");

  const [showNewLocation, setShowNewLocation] = useState(false);
  const [newLocationCode, setNewLocationCode] = useState("");
  const [newLocationName, setNewLocationName] = useState("");

  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const router = useRouter();

  function loadCategories() {
    assetCategoryService.list().then(setCategories).catch(() => setCategories([]));
  }
  function loadLocations() {
    assetLocationService.list().then(setLocations).catch(() => setLocations([]));
  }

  useEffect(() => {
    loadCategories();
    loadLocations();
  }, []);

  async function createCategory() {
    if (!newCategoryName.trim()) return;
    try {
      const created = await assetCategoryService.create({
        name: newCategoryName,
        description: newCategoryDesc || undefined,
      });
      loadCategories();
      setCategoryId(created.id);
      setShowNewCategory(false);
      setNewCategoryName("");
      setNewCategoryDesc("");
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to create category.");
    }
  }

  async function createLocation() {
    if (!newLocationCode.trim() || !newLocationName.trim()) return;
    try {
      const created = await assetLocationService.create({
        code: newLocationCode,
        name: newLocationName,
      });
      loadLocations();
      setLocationId(created.id);
      setShowNewLocation(false);
      setNewLocationCode("");
      setNewLocationName("");
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to create location.");
    }
  }

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!assetTag.trim() || !name.trim()) {
      setError("Asset tag and name are required.");
      return;
    }
    setError(null);
    setSubmitting(true);
    try {
      const created = await assetService.create({
        assetTag,
        name,
        categoryId: categoryId || null,
        locationId: locationId || null,
        criticality,
        manufacturer: manufacturer || undefined,
        model: model || undefined,
        serialNumber: serialNumber || undefined,
        installDate: installDate || null,
      });
      setAssetTag("");
      setName("");
      setManufacturer("");
      setModel("");
      setSerialNumber("");
      setInstallDate("");
      onCreated?.();
      router.push(`/assets/${created.id}`);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to create asset.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={onSubmit} className="max-w-2xl rounded-lg border border-slate-200 bg-white p-5">
      <ErrorBanner message={error} />
      <div className="mb-3 grid grid-cols-2 gap-3">
        <div>
          <label className="mb-1 block text-sm font-medium text-slate-700">Asset tag</label>
          <input
            className="w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            value={assetTag}
            onChange={(e) => setAssetTag(e.target.value)}
          />
        </div>
        <div>
          <label className="mb-1 block text-sm font-medium text-slate-700">Name</label>
          <input
            className="w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            value={name}
            onChange={(e) => setName(e.target.value)}
          />
        </div>
      </div>

      <div className="mb-3">
        <label className="mb-1 block text-sm font-medium text-slate-700">Category</label>
        <div className="flex items-center gap-2">
          <select
            className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={categoryId}
            onChange={(e) => setCategoryId(Number(e.target.value))}
          >
            <option value={0}>None</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
          <button
            type="button"
            className="whitespace-nowrap text-sm text-blue-700 hover:underline"
            onClick={() => setShowNewCategory((v) => !v)}
          >
            + New
          </button>
        </div>
        {showNewCategory && (
          <div className="mt-2 flex items-center gap-2 rounded-md bg-slate-50 p-2">
            <input
              className="w-1/2 rounded-md border border-slate-300 px-2 py-1 text-sm"
              placeholder="Category name"
              value={newCategoryName}
              onChange={(e) => setNewCategoryName(e.target.value)}
            />
            <input
              className="w-1/2 rounded-md border border-slate-300 px-2 py-1 text-sm"
              placeholder="Description (optional)"
              value={newCategoryDesc}
              onChange={(e) => setNewCategoryDesc(e.target.value)}
            />
            <button
              type="button"
              onClick={createCategory}
              className="whitespace-nowrap rounded-md bg-slate-900 px-2 py-1 text-xs text-white"
            >
              Create
            </button>
          </div>
        )}
      </div>

      <div className="mb-3">
        <label className="mb-1 block text-sm font-medium text-slate-700">Location</label>
        <div className="flex items-center gap-2">
          <select
            className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={locationId}
            onChange={(e) => setLocationId(Number(e.target.value))}
          >
            <option value={0}>None</option>
            {locations.map((l) => (
              <option key={l.id} value={l.id}>
                {l.code} - {l.name}
              </option>
            ))}
          </select>
          <button
            type="button"
            className="whitespace-nowrap text-sm text-blue-700 hover:underline"
            onClick={() => setShowNewLocation((v) => !v)}
          >
            + New
          </button>
        </div>
        {showNewLocation && (
          <div className="mt-2 flex items-center gap-2 rounded-md bg-slate-50 p-2">
            <input
              className="w-1/2 rounded-md border border-slate-300 px-2 py-1 text-sm"
              placeholder="Code"
              value={newLocationCode}
              onChange={(e) => setNewLocationCode(e.target.value)}
            />
            <input
              className="w-1/2 rounded-md border border-slate-300 px-2 py-1 text-sm"
              placeholder="Name"
              value={newLocationName}
              onChange={(e) => setNewLocationName(e.target.value)}
            />
            <button
              type="button"
              onClick={createLocation}
              className="whitespace-nowrap rounded-md bg-slate-900 px-2 py-1 text-xs text-white"
            >
              Create
            </button>
          </div>
        )}
      </div>

      <div className="mb-3 grid grid-cols-3 gap-3">
        <div>
          <label className="mb-1 block text-sm font-medium text-slate-700">Criticality</label>
          <select
            className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={criticality}
            onChange={(e) => setCriticality(e.target.value)}
          >
            <option value="LOW">Low</option>
            <option value="MEDIUM">Medium</option>
            <option value="HIGH">High</option>
          </select>
        </div>
        <div>
          <label className="mb-1 block text-sm font-medium text-slate-700">Install date</label>
          <input
            type="date"
            className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={installDate}
            onChange={(e) => setInstallDate(e.target.value)}
          />
        </div>
        <div>
          <label className="mb-1 block text-sm font-medium text-slate-700">Serial number</label>
          <input
            className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={serialNumber}
            onChange={(e) => setSerialNumber(e.target.value)}
          />
        </div>
      </div>

      <div className="mb-4 grid grid-cols-2 gap-3">
        <div>
          <label className="mb-1 block text-sm font-medium text-slate-700">Manufacturer</label>
          <input
            className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={manufacturer}
            onChange={(e) => setManufacturer(e.target.value)}
          />
        </div>
        <div>
          <label className="mb-1 block text-sm font-medium text-slate-700">Model</label>
          <input
            className="w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
            value={model}
            onChange={(e) => setModel(e.target.value)}
          />
        </div>
      </div>

      <button
        type="submit"
        disabled={submitting}
        className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
      >
        {submitting ? "Creating..." : "Create asset"}
      </button>
    </form>
  );
}
