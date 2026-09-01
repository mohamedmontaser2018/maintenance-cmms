/// Summary of one sync push, used to show the technician what happened -
/// including conflicts, which are never silently swallowed.
class SyncRunResult {
  final int pushed;
  final int applied;
  final int alreadyApplied;
  final int conflictsClientWon;
  final int conflictsServerWon;
  final int errors;

  /// Work order ids whose status change lost a conflict (CONFLICT_SERVER_WON)
  /// - the caller should re-fetch these from the server and overwrite the
  /// local cache so the device stops showing a value that was rejected.
  final Set<int> workOrdersNeedingRefresh;

  const SyncRunResult({
    this.pushed = 0,
    this.applied = 0,
    this.alreadyApplied = 0,
    this.conflictsClientWon = 0,
    this.conflictsServerWon = 0,
    this.errors = 0,
    this.workOrdersNeedingRefresh = const {},
  });

  bool get hasConflicts => conflictsClientWon > 0 || conflictsServerWon > 0;
}
