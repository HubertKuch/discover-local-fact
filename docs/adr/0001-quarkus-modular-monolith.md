# 0001. Quarkus, one process, split into Maven modules

**Status:** Accepted, 2026-12-22

## Problem
The backend must be light, and data sources must be easy to add or switch off without touching the rest.

## Decision
- Quarkus 3.40 (LTS), Java 25 (LTS), Maven. Runs on the JVM.
- One process built from separate Maven modules:
```
fact-store     fact model, writes, database migrations
module-runner  module contract, scheduling, on/off switch  -> fact-store
api            GET /facts, read only                       (depends on none of the above)
modules/*      data sources, empty for now                 -> module-runner
app            assembles everything into one application   -> all
```
- The compiler guards the boundaries: what is not in `pom.xml` cannot be used.

## Alternatives
- **Spring Boot:** rejected as too heavy for this project.
- **Microservices:** separate deployments and network calls, with no gain while there is one database.
- **Packages in a single module:** one import is enough to break a boundary.
- **Quarkus 4.0, Java 27:** not LTS.
- **Native image:** longer builds, and fast startup does not help a process that runs all the time.

## Consequences
- A module that eats all the memory takes the API down too, so imports must stream ([0005](0005-streaming-import.md)).
- One running instance. A second one would need a scheduler lock.
