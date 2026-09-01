"use client";

import { RequireAuth } from "@/components/RequireAuth";
import { Dashboard } from "@/features/dashboard/Dashboard";

export default function Home() {
  return (
    <RequireAuth>
      <Dashboard />
    </RequireAuth>
  );
}
