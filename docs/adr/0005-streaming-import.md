# 0005. Streaming import, no files on disk

**Status:** Accepted, 2026-12-22

## Problem
A source can reach hundreds of MB once unpacked. We do not want it on disk or in memory.

## Decision
- We read on the fly: HTTP -> `ZipInputStream` -> line-by-line parser. Nothing is written to disk.
- A module keeps in memory only what will become facts. It stops reading once it has everything.
- Before downloading, it asks whether the source changed (`ETag` or `If-Modified-Since`). No change means no download.
- Every source has a timeout and a limit on unpacked bytes, to guard against broken files and ZIP bombs.

## Alternatives
- **Spring Batch, JBatch:** restart support and job history tables are not needed when an import can simply run again.
- **Temporary file:** has to be cleaned up, also after a crash.

## Consequences
- A dropped connection means starting over. Old facts stay ([0006](0006-fact-lifecycle.md)).
- A ZIP is read in order, so a module must cope with the order of files inside it.
