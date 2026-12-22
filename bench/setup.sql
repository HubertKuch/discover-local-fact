-- Synthetic facts (:rows): half clustered around 20 cities, 1% with a 500 km range, plus 0.1% global.
\timing on
\set ON_ERROR_STOP on
CREATE EXTENSION IF NOT EXISTS postgis;
SELECT setseed(0.42);
DROP TABLE IF EXISTS fact;
CREATE TABLE fact (
  id bigint GENERATED ALWAYS AS IDENTITY,
  module text NOT NULL,
  external_id text NOT NULL,
  text jsonb NOT NULL,
  attribution text NOT NULL,
  area geometry(Polygon, 4326),
  validity tstzrange NOT NULL,
  score smallint NOT NULL
);
CREATE TEMP TABLE city AS
  SELECT g AS n, 14.5 + random() * 9 AS lon, 49.5 + random() * 4.8 AS lat FROM generate_series(2, 20) g
  UNION ALL SELECT 1, 21.01, 52.23;
INSERT INTO fact (module, external_id, text, attribution, area, validity, score)
SELECT 'm' || (i % 10), i::text,
       jsonb_build_object('en', 'Did you know that this is synthetic fact number ' || i || ' of typical length?',
                          'pl', 'Czy wiesz, że to jest sztuczny fakt numer ' || i || ' o typowej długości?'),
       'Synthetic source',
       ST_Buffer(ST_SetSRID(ST_MakePoint(
           CASE WHEN i % 2 = 0 THEN c.lon + (r1 - 0.5) * 0.3 ELSE 14.2 + r1 * 9.8 END,
           CASE WHEN i % 2 = 0 THEN c.lat + (r2 - 0.5) * 0.2 ELSE 49.1 + r2 * 5.6 END), 4326)::geography,
         CASE WHEN i % 100 = 1 THEN 500000 ELSE 15000 END, 'quad_segs=4')::geometry,
       tstzrange(s, s + interval '2 hours'), (r4 * 100)::smallint
FROM (SELECT i, random() r1, random() r2, random() r4, now() + random() * interval '30 days' AS s
      FROM generate_series(1, :rows) i) x
JOIN city c ON c.n = 1 + (x.i / 2) % 20;
INSERT INTO fact (module, external_id, text, attribution, area, validity, score)
SELECT 'global', i::text, jsonb_build_object('en', 'Global fact ' || i, 'pl', 'Globalny fakt ' || i), 'Synthetic source', NULL, tstzrange(s, s + interval '1 day'), (random() * 100)::smallint
FROM (SELECT i, now() + random() * interval '30 days' AS s FROM generate_series(1, :rows / 1000) i) x;
ALTER TABLE fact ADD PRIMARY KEY (id);
CREATE UNIQUE INDEX fact_source_uq ON fact (module, external_id);
CREATE INDEX fact_expiry_ix ON fact (upper(validity));
CREATE INDEX fact_global_ix ON fact USING gist (validity) WHERE area IS NULL;
CREATE INDEX fact_area_ix ON fact USING gist (area, validity) WHERE area IS NOT NULL;
VACUUM ANALYZE fact;
