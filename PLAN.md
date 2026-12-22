# Plan: "Did you know…" backend

**Goal:** a working backend with no modules. Adding a source later must not require changes in the rest of the code.

Decisions and reasons are in [docs/adr](docs/adr/README.md). Source ideas are parked in [docs/module-notes.md](docs/module-notes.md).

## Stages
1. **Decisions.** ADRs, `AGENTS.md`, database benchmark. Done, accepted on 2026-12-22.
2. **Skeleton.** Maven modules from ADR 0001, `fact` table migration, application startup. Done: the application starts with zero modules.
3. **Writes.** `fact-store` with fact replacement. Done: tests show that a repeat changes nothing, an error breaks nothing, missing facts disappear, a fact without an `en` text is rejected, and the scheduled job deletes expired facts and leaves valid ones.
4. **Reads.** `GET /facts?lat=..&lon=..`. Done: it returns local and global facts in the `Accept-Language` language, falls back to `en`, and answers 400 to bad coordinates.
5. **Running modules.** Scheduling and the off switch. Done: one line disables a test-only module and its failure does not affect others.
6. **End-to-end measurement.** Target: p95 below 50 ms on 1M facts. Done: 9 ms on 1M, 41 ms on 5M (ADR 0003).
7. **First module: moon.** Announces full and new moons in `en` and `pl`. Done.
- **Satellites module.** Visible passes of the ISS and Zenit rocket bodies over Poland. Done.
- **Planets module.** Which bright "star" is a planet and where to look, anywhere in the world. Done.
- **Sky events module.** Eclipses visible from a place, and planets close to the Moon or to each other. Done.
- **Sun module.** Countdowns to solstices, equinoxes and the closest and farthest point from the Sun. Over Poland also the length of the day, shadows, late sunrises and nights without full darkness. Done.
8. **Widget.** Shows one fact at a time and changes it offline. Done when it works on the tablet with the network off.

## Assumptions
- No accounts, no notifications. We do not store the user's location.
- One instance, in containers on the local computer at first.
