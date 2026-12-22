# 0003. PostgreSQL with PostGIS, one `fact` table

**Status:** Accepted, 2026-12-22

## Problem
We search facts by place and time at once, among millions of records that keep changing. The query is: "the 20 best facts whose area contains my point and which are valid within the next 24 h".

## Decision
PostgreSQL 18 with PostGIS is the only database in the project. Facts live in one table:
```
fact(id, module, external_id, text jsonb, attribution, area, validity, score)
```
- `text`: all translations of the fact ([0007](0007-language-and-i18n.md)).
- `area`: polygon where the fact makes sense. `NULL` means everywhere.
- `validity`: a `tstzrange`, always with an end.
- Indexes:
  - GiST `(area, validity)` for local facts,
  - GiST `(validity)` for global facts (`area IS NULL`),
  - B-tree `(upper(validity))` for deletes,
  - unique `(module, external_id)` for replacement.
- Local and global facts are two subqueries of 20 rows each, merged at the end.

## Measurements
Laptop i5-12500H, `shared_buffers` 1 GB, synthetic data: half of the facts around 20 cities, 1% with a 500 km range. Every fourth query is Warsaw, the worst place. 8 parallel clients:

- 1M facts, GiST `(area, validity)`, `en` + `pl` texts: p50 13 ms, **p95 23 ms**, 580 queries/s
- 5M facts, GiST `(area, validity)`, single text: p50 72 ms, **p95 145 ms**, 105 queries/s
- 5M facts, separate GiST `(area)`, single text: p50 337 ms, p95 549 ms, 23 queries/s
- Deleting 153k facts out of 5M: 0.7 s

The 5M runs were made before translations were added and were not repeated.

**The target of p95 below 50 ms is met at 1M facts, but not at 5M.** Time depends on how many facts match the place and day. In Warsaw at 5M there are about 6k, and the database has to read them all to pick 20.

## Alternatives
- **Elasticsearch, MongoDB:** they search by location too, but cost more to run or handle transactional replacement less well. No gain at this scale.
- **SQLite, DuckDB:** a weaker fit for importing and reading at the same time.
- **Postgres without PostGIS:** we would write grids and distance checks by hand.
- **Redis:** facts would have to fit in RAM, and we would build the place, time and score filter ourselves.
- **Separate indexes for place and time:** almost 5 times slower at 5M (measured above).
- **Grid table with a ready ranking:** faster reads, but each fact takes many rows and writes get complicated. Too early for that.

## Consequences
- Every environment needs a PostGIS image, tests included.
- We keep the simple model. The phone fetches one batch per day, so even 100 queries/s leaves plenty of room.
- Modules should return only interesting facts. That is the cheapest optimization.
- When p95 on real data goes above 50 ms: first cache results per 10 km cell and language (the location is rounded anyway), only then change the model.
- To repeat: `./bench/run.sh` (1M) or `./bench/run.sh 5000000`.

## Update, 2026-12-22: index build method
The numbers above were taken on an index built in bulk after loading the data. On the same data, such an index reads about 2.5 times slower than one filled by inserts (593 vs 1431 queries/s at 1M). `buffering = on` fixes it (1410 queries/s) and stays in the index definition, so `REINDEX` keeps the speed. The migration uses it.

Whole API over HTTP, packaged application, 8 parallel clients, after a warm-up:

- 1M facts: p50 6 ms, **p95 9 ms**, 1337 requests/s
- 5M facts: p50 26 ms, **p95 41 ms**, 297 requests/s

The 50 ms target is therefore met at 5M as well, once the data is in the database cache. Right after loading 5M facts, with a cold cache, the query alone had p95 79 ms. The decision does not change.
