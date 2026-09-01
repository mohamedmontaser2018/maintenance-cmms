"use client";

import Link from "next/link";
import { useAuth } from "@/hooks/useAuth";

export function NavBar() {
  const { isAuthenticated, username, logout } = useAuth();

  if (!isAuthenticated) return null;

  return (
    <nav className="border-b border-slate-200 bg-white px-6 py-3 flex items-center justify-between">
      <div className="flex items-center gap-6">
        <span className="font-semibold text-slate-900">Maintenance CMMS</span>
        <Link href="/" className="text-sm text-slate-600 hover:text-slate-900">
          Dashboard
        </Link>
        <Link href="/assets" className="text-sm text-slate-600 hover:text-slate-900">
          Assets
        </Link>
        <Link href="/programs" className="text-sm text-slate-600 hover:text-slate-900">
          Programs
        </Link>
        <Link href="/work-orders" className="text-sm text-slate-600 hover:text-slate-900">
          Work Orders
        </Link>
        <Link href="/reports" className="text-sm text-slate-600 hover:text-slate-900">
          Reports
        </Link>
      </div>
      <div className="flex items-center gap-4 text-sm text-slate-600">
        <span>{username}</span>
        <button onClick={logout} className="text-slate-500 hover:text-slate-900 underline">
          Log out
        </button>
      </div>
    </nav>
  );
}
