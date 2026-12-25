# Load Tests (k6)

Shared by all studies and variants. The **user behaviour** lives here; the **load profiles with
their numbers** (rate, duration, repetitions) are set by each study when it runs a scenario.

```
lib/config.js      base URL, size of the seed data, search terms
lib/webshop.js     one function per API request (api/openapi.yaml)
lib/workload.js    user mix: 85 % reads, 15 % checkouts – one action = one request
lib/summary.js     shows values per request type in the summary (no pass/fail criteria)
scenarios/         smoke · steady (S2) · spike (S3) · single-request (S1, S1c, C1–C3) · sporadic (S4)
run.sh             runs a scenario and stores the result
results/           one folder per run (not in Git)
```

## Running

```bash
load-tests/run.sh smoke                                         # all endpoints once
RESEED=1 load-tests/run.sh steady -e RATE=20                    # S2: 5 min ramp-up, 15 min measurement
load-tests/run.sh spike -e RATE=20 -e FACTOR=10                 # S3: 10 × RATE at once
load-tests/run.sh single-request -e REQUEST=checkout            # one request (cold start)
load-tests/run.sh sporadic -e REQUESTS_PER_DAY=72 -e PROFILE=office
load-tests/run.sh sporadic -e TIME_SCALE=60                     # try out: one hour lasts one minute
```

The parameters of each scenario are described at the top of its file. `run.sh` uses a local `k6`
if installed (must be version 2.4.0, see `versions.md`), otherwise the k6 container of
`deploy/compose` (profile `load`).

Trace sampling is part of the setup of a run and the same for every variant: `steady` runs with
`OTEL_TRACES_SAMPLER_ARG=0.1`, all other scenarios with `1.0` (set in `deploy/compose/.env`, then
recreate the app). `run.sh` reads the value from the running app, refuses a run that does not match
and stores it in `meta.json` (`tracesSamplerArg`). Metrics and k6 results are never sampled.

## What a run stores

`results/<UTC time>-<scenario>/`:

| File | Content |
|------|---------|
| `meta.json` | scenario, variant, trace sampling of the app, k6 arguments, git commit (+ warning if uncommitted changes), k6 version, machine, seed fingerprint (with `RESEED=1`), resources from `deploy/compose/.env` |
| `summary.json` | k6 end-of-test summary, incl. p95 per request type for the measured phase |
| `raw.json.gz` | every request with its timings – for percentiles across repetitions |
| `k6.log` | console output |

Every request carries the tag `testid=<run id>`. In Grafana (<http://localhost:3000>, dashboard
**Webshop – Measurement**) the run can be selected and the k6 view (outside) compared with the
application view (inside).

## Rules for measurements

- **Before every run**, reset the data: `RESEED=1` (or `docker compose … run --rm seed`).
- **Discard the warm-up**: in `steady` only `scenario=measure` counts.
- **`dropped_iterations` > 0** means the app could not keep up with the requested rate: the run
  does not measure that rate and must be reported as overload.
- **k6 does not share CPUs with the app**: run it on another machine
  (`k6 run -e BASE_URL=http://<host>:8080 …`, with `K6_OTEL_GRPC_EXPORTER_ENDPOINT=<host>:4317`
  for Grafana) or pin it to its own cores (`K6_CPUSET` in `.env`).
- **Commit first**: a result is only traceable if `meta.json` shows `gitDirty: false`.
- Scale-to-zero (waiting for zero replicas before `single-request` and `spike`) is done by the
  platform setup of the study, not by k6.
