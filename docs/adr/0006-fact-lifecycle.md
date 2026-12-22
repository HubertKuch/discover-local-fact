# 0006. Fact lifecycle: replacing and deleting

**Status:** Accepted, 2026-12-22

## Problem
Facts age quickly and should disappear soon after they expire. A failed import must not empty the database.

## Decision
All writes and deletes live in `fact-store`. They work the same for every module.

**Replacing**
- A module returns its full set of facts. `fact-store` replaces them in one transaction: adds new ones, updates changed ones, deletes missing ones. Unchanged facts are not touched.
- The transaction starts only after the whole source has been read.
- An exception in a module means no database changes. An empty result counts as an error, because it usually means a broken source.
- Every fact has an end of validity. Open-ended facts are rejected, already expired ones are not written.

**Deleting expired facts**
- The API skips expired facts immediately. A scheduled job deletes them at most one hour after `upper(validity)`.
- The job runs at startup and every 30 minutes (`@Scheduled(every = "30m")`). An hourly job would miss the limit by its own running time.
- It deletes in batches of 10,000, each in its own transaction, until nothing is left:
```sql
DELETE FROM fact WHERE id IN (
  SELECT id FROM fact
  WHERE upper(validity) <= now()
  ORDER BY upper(validity)
  LIMIT 10000
  FOR UPDATE SKIP LOCKED
);
```
- `SKIP LOCKED` keeps it from waiting for a running import. Skipped rows go in the next run.
- Runs do not overlap (`concurrentExecution = SKIP`).
- Each run logs how many facts it deleted. A failed run is logged as an error and the next one tries again.

## Alternatives
- **Delete all and insert again:** rewrites the table and its indexes even when nothing changed.
- **Partitions by date:** fast deletes, but the unique key `(module, external_id)` would have to include the date. Reconsider when the scheduled delete becomes a problem.
- **Nightly delete:** expired facts would stay for up to a day.
- **`pg_cron`:** an extra extension in the database, and logic hidden outside the code.
- **Each module cleans up after itself:** repeated code, and facts of a broken module would stay forever.

## Consequences
- `external_id` must be stable between imports. Otherwise each import rewrites everything.
- The one-hour limit holds while the application is running. After downtime, the startup run catches up.
