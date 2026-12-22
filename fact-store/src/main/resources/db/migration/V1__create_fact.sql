CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE fact (
  id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  module      text NOT NULL,
  external_id text NOT NULL,
  text        jsonb NOT NULL CHECK (text ? 'en'),
  attribution text NOT NULL,
  area        geometry(Polygon, 4326),
  validity    tstzrange NOT NULL CHECK (NOT isempty(validity) AND NOT lower_inf(validity) AND NOT upper_inf(validity)),
  score       smallint NOT NULL CHECK (score BETWEEN 0 AND 100),
  CONSTRAINT fact_source_uq UNIQUE (module, external_id)
);

COMMENT ON COLUMN fact.module IS 'Origin label. Used only to replace and delete facts.';
COMMENT ON COLUMN fact.area IS 'Where the fact makes sense. NULL means everywhere.';

-- Without buffering, a bulk build (REINDEX, restore from backup) gives an index about 2.5 times slower to read.
CREATE INDEX fact_area_ix ON fact USING gist (area, validity) WITH (buffering = on) WHERE area IS NOT NULL;
CREATE INDEX fact_global_ix ON fact USING gist (validity) WHERE area IS NULL;
CREATE INDEX fact_expiry_ix ON fact (upper(validity));
