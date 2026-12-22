# 0004. Plain SQL over JDBC, virtual threads

**Status:** Accepted, 2026-12-22

## Problem
There is one table, one important PostGIS query and bulk writes. The code should be fast and simple.

## Decision
- JDBC with the Agroal pool, handwritten SQL, Flyway migrations.
- The endpoint runs on virtual threads (`@RunOnVirtualThread`). The code stays plain and blocking.
- Bulk writes use `COPY` into a temporary table, then plain SQL from there.
- The connection pool is small and limits the load on the database.
- We optimize after measuring. Benchmark scripts live in `bench/`.

## Alternatives
- **Hibernate/Panache:** time ranges, geometry and `COPY` need handwritten SQL anyway.
- **Reactive client:** harder code, while the bottleneck is the database, not threads.
- **Cache (Redis, Caffeine):** not needed at the start. [0003](0003-postgres-postgis.md) says when to come back to it.

## Consequences
- SQL is tested against real PostGIS, not H2.
