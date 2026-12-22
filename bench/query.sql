-- Top 20 facts for 24 h at a random point; every fourth query is Warsaw (the worst case).
\set w random(1, 4)
\set lon case when :w = 1 then 21.01 else random(1450, 2350) / 100.0 end
\set lat case when :w = 1 then 52.23 else random(4950, 5430) / 100.0 end
SELECT id, coalesce(text ->> 'pl', text ->> 'en') AS text, attribution, validity, score FROM (
  (SELECT id, text, attribution, validity, score FROM fact
    WHERE ST_Covers(area, ST_SetSRID(ST_MakePoint(:lon, :lat), 4326))
      AND validity && tstzrange(now(), now() + interval '24 hours')
    ORDER BY score DESC, id LIMIT 20)
  UNION ALL
  (SELECT id, text, attribution, validity, score FROM fact
    WHERE area IS NULL AND validity && tstzrange(now(), now() + interval '24 hours')
    ORDER BY score DESC, id LIMIT 20)
) f ORDER BY score DESC, id LIMIT 20;
