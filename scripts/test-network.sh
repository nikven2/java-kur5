#!/usr/bin/env bash
set -euo pipefail

mkdir -p target
work=$(mktemp -d "$PWD/target/network-test.XXXXXXXX")
pid=
cleanup() {
    if [[ -n "$pid" ]]; then kill "$pid" 2>/dev/null || true; wait "$pid" 2>/dev/null || true; fi
    rm -rf "$work"
}
trap cleanup EXIT

cp data/locks.txt "$work/locks.txt"
cat > "$work/application.properties" <<CONFIG
server.host=127.0.0.1
server.bind=127.0.0.1
server.port=${TEST_TCP_PORT:-19090}
network.timeout.ms=5000
server.data=$work/locks.txt
statistics.host=127.0.0.1
statistics.port=${TEST_UDP_PORT:-19091}
statistics.period.ms=200
server.update.ms=100
CONFIG

java -Dremotelock.config="$work/application.properties" -cp target/classes remotelock.server.ServerMain > "$work/server.log" 2>&1 &
pid=$!
for ((i = 0; i < 50; i++)); do
    if grep -q '^TCP:' "$work/server.log"; then break; fi
    if ! kill -0 "$pid" 2>/dev/null; then cat "$work/server.log"; exit 1; fi
    sleep 0.1
done
grep '^TCP:' "$work/server.log"

for test in NetworkTest StatisticsTest; do
    java -Dremotelock.config="$work/application.properties" -cp target/classes:target/test-classes "remotelock.$test"
done
