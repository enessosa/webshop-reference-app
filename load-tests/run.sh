#!/usr/bin/env bash
# Runs a k6 scenario and stores everything a measurement needs in load-tests/results/<run id>/:
#   summary.json  end-of-test summary (k6 --summary-export)
#   raw.json.gz   every single request (k6 -o json), for own percentiles across repetitions
#   meta.json     what was measured: scenario, variant, parameters, versions, git commit, machine
#   k6.log        console output
# Every request carries the tag testid=<run id>; the Grafana dashboard "Webshop – Measurement"
# filters by it.
#
# Usage:  load-tests/run.sh <scenario> [k6 options …]
#         load-tests/run.sh steady -e RATE=20 -e RAMP=5m -e DURATION=15m
#
# Environment:
#   BASE_URL   app under test (default http://localhost:8080; inside Docker http://app:8080)
#   VARIANT    name of the variant for meta.json (default: APP_VARIANT from deploy/compose/.env)
#   RESEED=1   reset the data with the seed before the run (app must run in this compose setup)
#   K6_OTEL_GRPC_EXPORTER_ENDPOINT  with a local k6: also send k6 metrics to Grafana (host:4317)
#
# Refuses to run if the trace sampling of the app does not match the scenario (see below).
#
# Uses a local k6 if installed, otherwise the k6 container of deploy/compose (profile "load").
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
COMPOSE=(docker compose -f "$ROOT/deploy/compose/docker-compose.yml")
ENV_FILE="$ROOT/deploy/compose/.env"

SCENARIO="${1:?usage: run.sh <scenario> [k6 options]}"
shift
[[ -f "$ROOT/load-tests/scenarios/$SCENARIO.js" ]] || { echo "Unknown scenario: $SCENARIO" >&2; exit 1; }

env_value() {   # value of a key in deploy/compose/.env, empty if missing
  [[ -f "$ENV_FILE" ]] && sed -n "s/^$1=//p" "$ENV_FILE" | tail -1 || true
}
json() {        # JSON string literal
  local s=${1//\\/\\\\}
  s=${s//\"/\\\"}
  s=${s//$'\n'/\\n}
  printf '"%s"' "$s"
}

# Trace sampling is set when the app starts (OTEL_TRACES_SAMPLER_ARG in deploy/compose/.env) and is the
# same for every variant: 0.1 for steady, 1.0 for the other scenarios; smoke is not a measurement.
case "$SCENARIO" in
  smoke)  WANT_SAMPLER="" ;;
  steady) WANT_SAMPLER="0.1" ;;
  *)      WANT_SAMPLER="1.0" ;;
esac
SAMPLER="$("${COMPOSE[@]}" exec -T app printenv OTEL_TRACES_SAMPLER_ARG 2>/dev/null || true)"
if [[ -z "$SAMPLER" ]]; then
  SAMPLER="unknown"
  if [[ -n "$WANT_SAMPLER" && -z "${BASE_URL:-}" ]]; then
    echo "The app of deploy/compose is not running (docker compose … up -d)." >&2
    exit 1
  fi
  [[ -n "$WANT_SAMPLER" ]] && echo "Warning: app outside this compose setup, trace sampling not checked." >&2
elif [[ -n "$WANT_SAMPLER" ]] && ! awk -v a="$SAMPLER" -v b="$WANT_SAMPLER" 'BEGIN { exit !(a + 0 == b + 0) }'; then
  echo "OTEL_TRACES_SAMPLER_ARG of the app is $SAMPLER, scenario $SCENARIO needs $WANT_SAMPLER:" >&2
  echo "set it in deploy/compose/.env and recreate the app (docker compose … up -d app)." >&2
  exit 1
fi

RUN_ID="$(date -u +%Y%m%dT%H%M%SZ)-$SCENARIO"
OUT="$ROOT/load-tests/results/$RUN_ID"
mkdir -p "$OUT"
VARIANT="${VARIANT:-$(env_value APP_VARIANT)}"
VARIANT="${VARIANT:-app-spring-modulith}"

SEED_OUTPUT=""
if [[ "${RESEED:-0}" == "1" ]]; then
  echo "Resetting the data with the seed …"
  SEED_OUTPUT="$("${COMPOSE[@]}" run --rm seed 2>&1 | tail -2)"
  echo "$SEED_OUTPUT"
fi

if command -v k6 >/dev/null 2>&1; then
  RUNNER="local"
  K6_VERSION="$(k6 version | head -1)"
  OUTPUTS=(-o "json=$OUT/raw.json.gz")
  [[ -n "${K6_OTEL_GRPC_EXPORTER_ENDPOINT:-}" ]] && OUTPUTS+=(-o opentelemetry)
  CMD=(k6 run "${OUTPUTS[@]}" --summary-export "$OUT/summary.json" --tag "testid=$RUN_ID"
       -e "BASE_URL=${BASE_URL:-http://localhost:8080}" "$@" "$ROOT/load-tests/scenarios/$SCENARIO.js")
  TARGET="${BASE_URL:-http://localhost:8080}"
else
  RUNNER="docker"
  K6_VERSION="$("${COMPOSE[@]}" --profile load run --rm --no-deps k6 version 2>/dev/null | head -1)"
  CMD=("${COMPOSE[@]}" --profile load run --rm --user "$(id -u):$(id -g)"
       ${BASE_URL:+-e "BASE_URL=$BASE_URL"}
       k6 run -o "json=/results/$RUN_ID/raw.json.gz" -o opentelemetry
       --summary-export "/results/$RUN_ID/summary.json" --tag "testid=$RUN_ID" "$@" "/scripts/scenarios/$SCENARIO.js")
  TARGET="${BASE_URL:-http://app:8080}"
fi

GIT_COMMIT="$(git -C "$ROOT" rev-parse --short HEAD 2>/dev/null || echo unknown)"
GIT_DIRTY="$([[ -n "$(git -C "$ROOT" status --porcelain 2>/dev/null)" ]] && echo true || echo false)"
{
  echo "{"
  echo "  \"runId\": $(json "$RUN_ID"),"
  echo "  \"scenario\": $(json "$SCENARIO"),"
  echo "  \"variant\": $(json "$VARIANT"),"
  echo "  \"baseUrl\": $(json "$TARGET"),"
  echo "  \"tracesSamplerArg\": $(json "$SAMPLER"),"
  echo "  \"k6Arguments\": $(json "$*"),"
  echo "  \"startedAt\": $(json "$(date -u +%Y-%m-%dT%H:%M:%SZ)"),"
  echo "  \"gitCommit\": $(json "$GIT_COMMIT"),"
  echo "  \"gitDirty\": $GIT_DIRTY,"
  echo "  \"k6\": $(json "$K6_VERSION ($RUNNER)"),"
  echo "  \"machine\": $(json "$(uname -srm)"),"
  echo "  \"seed\": $(json "$SEED_OUTPUT"),"
  echo "  \"composeEnv\": $(json "$( [[ -f "$ENV_FILE" ]] && grep -v '^#' "$ENV_FILE" | grep -v '^$' || echo 'defaults')")"
  echo "}"
} > "$OUT/meta.json"

[[ "$GIT_DIRTY" == "true" ]] && echo "Warning: uncommitted changes – the result is not traceable to a commit." >&2
echo "Run $RUN_ID → $OUT"
set +e
"${CMD[@]}" 2>&1 | tee "$OUT/k6.log"
STATUS=${PIPESTATUS[0]}
set -e
echo "Results: $OUT"
exit "$STATUS"
