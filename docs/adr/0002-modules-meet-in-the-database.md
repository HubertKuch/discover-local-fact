# 0002. Modules and the API meet only in the database

**Status:** Accepted, 2026-12-22

## Problem
The fact table should know where a record came from, but nothing may depend on it.

## Decision
```
module <-> database <-> API <-> widget
```
- A module knows only its contract: a name, a schedule and a method that returns facts.
- A module does not import another module, does not read its data and is never called by the API.
- The `module` column is a label. Only writes use it, to replace and delete facts. The API does not filter or sort by it.
- Everything the API shows is stored in the fact itself: translated texts, score, area, validity and `attribution`.
- One line switches a module off: `modules.<name>.enabled=false`. On startup, facts of modules that are not enabled are removed.
- The phone talks to the API, never to Postgres, because the database password would end up in the APK.

## Alternatives
- **The API calls modules live:** a slow source slows the response, and a failing module breaks the API.
- **A queue (Kafka, RabbitMQ):** one more service to run, and the database still has to hold the facts.

## Consequences
- Modules compute location-dependent facts ahead of time, for example for a grid of points.
- Data is as fresh as the module's last run.
- A new module needs no change in the API or the widget.
