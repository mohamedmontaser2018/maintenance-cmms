/**
 * Distinguishes data entered on the web from data that arrived through the
 * mobile app's offline outbox sync - the project's headline feature. A
 * dispatcher looking at a work order's materials/labor should be able to
 * tell at a glance what a technician logged in the field offline versus
 * what was typed in on the web.
 */
export function SourceBadge({ source }: { source: string }) {
  if (source === "MOBILE") {
    return (
      <span className="inline-flex items-center gap-1 rounded-full bg-violet-100 px-2.5 py-0.5 text-xs font-medium text-violet-800">
        <span aria-hidden>📱</span> Mobile sync
      </span>
    );
  }
  return (
    <span className="inline-flex items-center gap-1 rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-medium text-slate-600">
      <span aria-hidden>🖥</span> Web
    </span>
  );
}
