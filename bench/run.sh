#!/usr/bin/env bash
# Measures the fact query. Usage: ./run.sh [number of facts, default 1000000]
# The container is temporary and disappears once stopped.
set -euo pipefail
cd "$(dirname "$0")"
rows="${1:-1000000}"
name="funny-news-bench-$$"
podman run -d --rm --pull=never --name "$name" --shm-size=1g -e POSTGRES_PASSWORD=bench \
  docker.io/postgis/postgis:18-3.6-alpine \
  -c shared_buffers=1GB -c maintenance_work_mem=1GB -c max_wal_size=8GB -c jit=off >/dev/null
trap 'podman stop -t 3 "$name" >/dev/null' EXIT
until podman exec "$name" pg_isready -h 127.0.0.1 -U postgres -q; do sleep 1; done
podman exec -i "$name" psql -q -h 127.0.0.1 -U postgres -v rows="$rows" -f - < setup.sql >/dev/null
podman exec -i "$name" sh -c 'cat > /tmp/query.sql' < query.sql
for clients in 1 8; do
  echo "== facts: $rows, clients: $clients"
  podman exec "$name" pgbench -h 127.0.0.1 -U postgres -n -M prepared -f /tmp/query.sql \
    -c "$clients" -j "$clients" -T 10 -l --log-prefix="/tmp/lat$clients" postgres | grep -E 'tps|failed'
  podman exec "$name" sh -c "cat /tmp/lat$clients.*" | awk '{print $3 / 1000}' | sort -n |
    awk '{a[NR] = $1} END {printf "p50 %.1f ms, p95 %.1f ms, p99 %.1f ms\n", a[int(NR*.5)], a[int(NR*.95)], a[int(NR*.99)]}'
done
