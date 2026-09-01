"use client";

import { useEffect, useState } from "react";
import { programService } from "@/services/programService";
import { MaintenanceProgramResponse } from "@/types/api";
import { StatusBadge } from "@/components/StatusBadge";
import { ErrorBanner } from "@/components/ErrorBanner";
import { ApiError } from "@/utils/apiError";

export function ProgramList({ reloadKey }: { reloadKey?: number }) {
  const [programs, setPrograms] = useState<MaintenanceProgramResponse[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    programService
      .list()
      .then(setPrograms)
      .catch((e) => setError(e instanceof ApiError ? e.message : "Failed to load programs."));
  }, [reloadKey]);

  return (
    <div>
      <ErrorBanner message={error} />
      <table className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-slate-200 text-left text-slate-500">
            <th className="py-2 pr-4">Name</th>
            <th className="py-2 pr-4">Description</th>
            <th className="py-2 pr-4">Status</th>
          </tr>
        </thead>
        <tbody>
          {programs.map((p) => (
            <tr key={p.id} className="border-b border-slate-100">
              <td className="py-2 pr-4 font-medium text-slate-900">{p.name}</td>
              <td className="py-2 pr-4">{p.description ?? "-"}</td>
              <td className="py-2 pr-4">
                <StatusBadge status={p.status} />
              </td>
            </tr>
          ))}
          {programs.length === 0 && (
            <tr>
              <td colSpan={3} className="py-6 text-center text-slate-400">
                No maintenance programs yet.
              </td>
            </tr>
          )}
        </tbody>
      </table>
    </div>
  );
}
