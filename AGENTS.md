# AGENTS.md

Backend for a "Did you know…" Android widget. It collects facts from different sources and returns those that match a place and time.

**State:** the backend core works with zero modules. Data source modules are added one at a time, only when asked.

## Where things are
- `docs/adr/`: architecture decisions. Read them before changing the structure, database or dependencies.
- `PLAN.md`: stages.
- `docs/module-notes.md`: ideas for sources. Do not implement them unless asked.
- `bench/`: database benchmark.
- `fact-store/`, `module-runner/`, `api/`, `app/`: the backend, described in ADR 0001.
- `widget/`: the Android widget, a separate Gradle project. See ADR 0008.
- `modules/<module>/`: data sources. `modules/moon/` is the example to follow.

## Adding a module
1. Create `modules/<module>/` with the package `dev.funnynews.modules.<module>`, depending only on `module-runner`.
2. Implement `FactModule` as an `@ApplicationScoped` bean.
3. Put texts in `messages_en.properties` and `messages_pl.properties` next to the class and render them with `Messages`.
4. Mind the time zone. A global fact (no area) never says "today", "tomorrow" or an hour. A local fact may, in the time zone of its area.
5. Add the module to the root `pom.xml` and to `app/pom.xml`. Nothing else changes.

## Stack
Quarkus 3.40 LTS, Java 25, Maven, PostgreSQL 18 + PostGIS, JDBC, Flyway. Containers run on `podman`.

## Rules we do not break
1. Modules and the API meet only in the database. `api` depends on no module.
2. A module does not depend on another module.
3. The `module` column is a label. Apart from writing and deleting, nothing depends on it: no `if module == ...`.
4. One line switches a module off: `modules.<name>.enabled=false`.
5. Large sources are streamed. No files on disk, never the whole source in memory.
6. A failed import does not change the database.
7. Every fact has an end of validity and is deleted within an hour after it.
8. We do not store or log the user's location.

## Language
- Everything in the repository is in English: code, comments, docs, logs, commits.
- User-facing texts live only in i18n files, in `en` and `pl`. Never hardcode them. See ADR 0007.

## Code
- The simplest solution that follows the rules. No abstractions or configuration "just in case".
- Handwritten SQL, always parameterized. No ORM.
- Add a dependency only when the JDK, Quarkus or Postgres is not enough.
- Optimize after measuring, with numbers before and after.
- Test the database against real PostGIS, not H2.
- Changing a decision means a new ADR, not a quiet departure from the old one.

## Git
- Short-lived branches from `main`: `feature/...`, `fix/...`, `docs/...`. Tests pass before every merge.
- Linear history, no merge commits: `git rebase main`, then `git merge --ff-only`.
- One logical change per commit, messages like `feat: ...`, with the reason in the body.
- Versions follow SemVer. Releases are tagged `vX.Y.Z`.

## Commands
The application runs only in containers, never directly on the host.
- `cp .env.example .env` and set the password: once, before the first start.
- `podman compose up -d --build`: build and start the database and the API at `http://127.0.0.1:8090/facts?lat=52.2&lon=21`.
- `podman compose logs -f app`: logs. `podman compose down`: stop, data stays in the volume.

Widget (needs the Android SDK, run in `widget/`):
- `./gradlew testDebugUnitTest lintDebug assembleDebug`: tests, lint and APK.
- `adb reverse tcp:8090 tcp:8090 && ./gradlew installDebug`: install on a tablet connected by USB. The tablet reaches the backend through the cable.
- Over Wi-Fi: set `APP_BIND` in `.env`, then enter `http://<LAN address>:8090` in the application, or build with `-PapiUrl=...` to change the default.

Backend tests need Java 25 (`sdk env`) and start PostGIS on their own, in a container.
- `mvn -T 1C verify`: build and all tests.
- `./bench/run.sh`: database and API benchmark on 1M facts in a temporary container, about 1.5 minutes. Build first. Pass another number as an argument (5M takes over 7 minutes). Needs the local image `postgis/postgis:18-3.6-alpine`.
