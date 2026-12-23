# Module notes, for later

These modules do not exist yet. The findings are kept so nobody has to check them twice (as of 2026-12-22).

## Trains: timetable
- Source: `mkuran.pl/gtfs/polish_trains.zip`, data from PKP PLK. 31 MB ZIP, 30 days ahead, 20k trips, 374k stop times.
- `stop_times` comes before `trips` in the ZIP. Keep only interesting trips in memory and add their names at the end. Stop reading before `shapes` (76 MB, not needed).
- The server returns `Last-Modified`.
- Store only international and very long trips. Prague, Vienna, Berlin and Budapest are there. No Croatian stations (Rijeka, Zagreb, Split) at the moment.
- PLK requires naming the source and the time the data was created and obtained, and informing them that it is being processed.

## Trains: promotions
- Promo tickets have levels I to IX. The "Łowcy Promo" page shows daily deals.
- The list is loaded by a script, no public API was found, and the page looks protected against bots. We do not bypass that. Ask PKP Intercity for access.
- Possible start: general offers from regular pages.
- Write "half price" only when both prices are known.

## Other ideas
- Cloud forecast for ISS passes, weather, aurora, earthquakes, meteor showers, anniversaries.
- Free Open-Meteo: non-commercial use only, under 10,000 requests per day.
