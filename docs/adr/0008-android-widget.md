# 0008. A plain Android widget that works offline

**Status:** Proposed, 2026-12-22

## Problem
The widget shows one short text. It should change during the day without a network, use little battery and not track the user.

## Decision
- Kotlin with the platform widget API (`AppWidgetProvider`, `RemoteViews`), in `widget/`, as a separate Gradle project. Android 8 or newer.
- The API returns facts for the next 24 hours. The widget stores them, refreshes every 6 hours and shows only facts where `validFrom` <= now < `validTo`.
- A new fact appears every 30 minutes, or when one starts or ends. An inexact alarm that does not wake the device triggers the change.
- The location is approximate, rounded to 0.1 degree before it is stored or sent, and read only while the application screen is open.
- Plain HTTP works only in debug builds. A release needs HTTPS.

## Alternatives
- **Glance:** pulls in Compose for a single text.
- **Location in the background:** needs an extra permission and constant tracking. The user can tap the widget to update the place.
- **Exact alarms:** need a special permission, and nobody notices a few minutes.

## Consequences
- After a trip, the widget shows facts for the old place until the user opens the application.
- Without a network for over 24 hours, the facts run out and the widget says so.
