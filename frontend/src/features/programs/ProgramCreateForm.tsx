"use client";

import { useEffect, useState } from "react";
import { programService } from "@/services/programService";
import { assetCategoryService } from "@/services/assetService";
import { AssetCategoryResponse } from "@/types/api";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function ProgramCreateForm({ onCreated }: { onCreated: () => void }) {
  const [categories, setCategories] = useState<AssetCategoryResponse[]>([]);
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [categoryId, setCategoryId] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    assetCategoryService.list().then(setCategories).catch(() => setCategories([]));
  }, []);

  async function onSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!name.trim()) {
      setError("Program name is required.");
      return;
    }
    setError(null);
    setSubmitting(true);
    try {
      await programService.create({
        name,
        description: description || undefined,
        assetCategoryId: categoryId || null,
      });
      setName("");
      setDescription("");
      setCategoryId(0);
      onCreated();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "Failed to create program.");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={onSubmit} className="max-w-xl rounded-lg border border-slate-200 bg-white p-4">
      <ErrorBanner message={error} />
      <div className="mb-3 grid grid-cols-2 gap-3">
        <input
          className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
          placeholder="Program name"
          value={name}
          onChange={(e) => setName(e.target.value)}
        />
        <select
          className="rounded-md border border-slate-300 px-2 py-1.5 text-sm"
          value={categoryId}
          onChange={(e) => setCategoryId(Number(e.target.value))}
        >
          <option value={0}>Any asset category</option>
          {categories.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </select>
      </div>
      <textarea
        className="mb-3 w-full rounded-md border border-slate-300 px-2 py-1.5 text-sm"
        placeholder="Description (optional)"
        rows={2}
        value={description}
        onChange={(e) => setDescription(e.target.value)}
      />
      <button
        type="submit"
        disabled={submitting}
        className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-50"
      >
        {submitting ? "Creating..." : "Create program"}
      </button>
    </form>
  );
}
