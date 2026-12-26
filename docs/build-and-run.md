# Build & Run

```bash
mvn verify                                    # build + tests (domain, app with Testcontainers, seed)

# everything in Docker: PostgreSQL, app, seed (runs once the app is healthy), Grafana LGTM
cp deploy/compose/.env.example deploy/compose/.env       # resources, CPU pinning, variant
docker compose -f deploy/compose/docker-compose.yml up -d --build

# contract tests against the running variant (skipped without BASE_URL)
BASE_URL=http://localhost:8080 mvn -pl contract-tests verify

# load tests: results in load-tests/results/<run>/ (see load-tests/README.md)
load-tests/run.sh smoke
RESEED=1 load-tests/run.sh steady -e RATE=20   # needs OTEL_TRACES_SAMPLER_ARG=0.1 in .env, then `up -d app`

# reset the data (e.g. before a measurement)
docker compose -f deploy/compose/docker-compose.yml run --rm seed
```

Quarkus variant instead of Spring: `APP_VARIANT=app-quarkus-modulith` in `deploy/compose/.env` (or in front of `docker compose`).

Native variants: `APP_VARIANT=app-spring-modulith-native` or `app-quarkus-modulith-native`. The native compiler runs inside
the image build, so no local GraalVM is needed; it may use up to 10 GB of memory (`NATIVE_IMAGE_OPTIONS`
in the Dockerfile), so build one native image at a time.

Without Docker for the app: start only `postgres` and `otel-lgtm`, run `mvn -pl apps/spring-modulith spring-boot:run`
or `java -jar apps/quarkus-modulith/target/quarkus-app/quarkus-run.jar`, then `java -jar seed/target/seed.jar`.

Grafana: <http://localhost:3000>, folder **Webshop** → dashboard **Webshop – Measurement** (select the run by `testid`). Traces are in Tempo, service name `webshop`.
