"use client";

import { useState } from "react";
import { RequireAuth } from "@/components/RequireAuth";
import { ProgramList } from "@/features/programs/ProgramList";
import { ProgramCreateForm } from "@/features/programs/ProgramCreateForm";
import { ScheduleList } from "@/features/programs/ScheduleList";
import { ScheduleCreateForm } from "@/features/programs/ScheduleCreateForm";
import { useAuth } from "@/hooks/useAuth";

export default function ProgramsPage() {
  const [showCreateProgram, setShowCreateProgram] = useState(false);
  const [showCreateSchedule, setShowCreateSchedule] = useState(false);
  const [programReloadKey, setProgramReloadKey] = useState(0);
  const [scheduleReloadKey, setScheduleReloadKey] = useState(0);
  const { hasPermission } = useAuth();
  const canManage = hasPermission("PROGRAM_MANAGE");

  return (
    <RequireAuth>
      <div className="mb-4 flex items-center justify-between">
        <h1 className="text-xl font-semibold">Maintenance Programs</h1>
        {canManage && (
          <button
            onClick={() => setShowCreateProgram((v) => !v)}
            className="rounded-md bg-slate-900 px-3 py-1.5 text-sm text-white"
          >
            {showCreateProgram ? "Close" : "New program"}
          </button>
        )}
      </div>
      {showCreateProgram && (
        <div className="mb-8">
          <ProgramCreateForm
            onCreated={() => {
              setProgramReloadKey((k) => k + 1);
              setShowCreateProgram(false);
            }}
          />
        </div>
      )}
      <div className="mb-10">
        <ProgramList reloadKey={programReloadKey} />
      </div>

      <div className="mb-4 flex items-center justify-between">
        <h2 className="text-xl font-semibold">PM Schedules</h2>
        {canManage && (
          <button
            onClick={() => setShowCreateSchedule((v) => !v)}
            className="rounded-md bg-slate-900 px-3 py-1.5 text-sm text-white"
          >
            {showCreateSchedule ? "Close" : "New schedule"}
          </button>
        )}
      </div>
      {showCreateSchedule && (
        <div className="mb-8">
          <ScheduleCreateForm
            onCreated={() => {
              setScheduleReloadKey((k) => k + 1);
              setShowCreateSchedule(false);
            }}
          />
        </div>
      )}
      <ScheduleList reloadKey={scheduleReloadKey} />
    </RequireAuth>
  );
}
