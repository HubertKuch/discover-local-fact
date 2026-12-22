#!/usr/bin/env bash
# Measures the fact query and the whole API. Usage: ./run.sh [number of facts, default 1000000]
# Build the application first. The database container is temporary and disappears once stopped.
set -euo pipefail
cd "$(dirname "$0")"
rows="${1:-1000000}"
name="funny-news-bench-$$"
port=18080
jar=../app/target/quarkus-app/quarkus-run.jar
[ -f "$jar" ] || { echo "Build first: mvn -T 1C verify" >&2; exit 1; }

podman run -d --rm --pull=never --name "$name" --shm-size=1g -e POSTGRES_PASSWORD=bench -p 127.0.0.1::5432 \
  docker.io/postgis/postgis:18-3.6-alpine \
  -c shared_buffers=1GB -c maintenance_work_mem=1GB -c max_wal_size=8GB -c jit=off >/dev/null
app=
trap '[ -z "$app" ] || kill "$app"; podman stop -t 3 "$name" >/dev/null' EXIT
until podman exec "$name" pg_isready -h 127.0.0.1 -U postgres -q; do sleep 1; done

# The application creates the table. It has to start before the data is loaded,
# because on startup it removes facts of modules it does not know.
QUARKUS_DATASOURCE_JDBC_URL="jdbc:postgresql://$(podman port "$name" 5432)/postgres" \
QUARKUS_DATASOURCE_USERNAME=postgres QUARKUS_DATASOURCE_PASSWORD=bench \
QUARKUS_HTTP_HOST=127.0.0.1 QUARKUS_HTTP_PORT=$port java -jar "$jar" > ../target/bench-app.log 2>&1 &
app=$!
until curl -sf "http://127.0.0.1:$port/facts?lat=52&lon=21" >/dev/null; do
  kill -0 "$app" || { cat ../target/bench-app.log >&2; app=; exit 1; }
  sleep 0.5
done
podman exec -i "$name" psql -q -h 127.0.0.1 -U postgres -v rows="$rows" -f - < setup.sql >/dev/null

echo "== database, facts: $rows, clients: 8"
podman exec -i "$name" sh -c 'cat > /tmp/query.sql' < query.sql
podman exec "$name" pgbench -h 127.0.0.1 -U postgres -n -M prepared -f /tmp/query.sql \
  -c 8 -j 8 -T 10 -l --log-prefix=/tmp/lat postgres | grep -E 'tps|failed'
podman exec "$name" sh -c 'cat /tmp/lat.*' | awk '{print $3 / 1000}' | sort -n |
  awk '{a[NR] = $1} END {printf "p50 %.1f ms, p95 %.1f ms, p99 %.1f ms\n", a[int(NR*.5)], a[int(NR*.95)], a[int(NR*.99)]}'
echo "== API, facts: $rows, clients: 8"
java ApiLoad.java "http://127.0.0.1:$port" 8 5 10
