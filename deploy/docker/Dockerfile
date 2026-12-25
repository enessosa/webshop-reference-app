# syntax=docker/dockerfile:1
# Images of the variants and the seed, built from the whole repository (context = repository root):
#   docker build -f deploy/docker/Dockerfile --target app-spring-modulith -t webshop/app-spring-modulith .
#   docker build -f deploy/docker/Dockerfile --target app-quarkus-modulith -t webshop/app-quarkus-modulith .
#   docker build -f deploy/docker/Dockerfile --target seed -t webshop/seed .
# docker-compose.yml builds them the same way. Base images are pinned by digest (versions.md).
#
# Every target has its own build stage that compiles only its module (and the domain): a build of
# one target does not build the others, so the clean build time (Study 01, B1) is per variant.

FROM maven:3.9.12-eclipse-temurin-25@sha256:4f82a03a7d6679281952d628131299b1be88d7030a49c6a2b7d2ba2642e44e3e AS maven
WORKDIR /src
COPY . .

# the Maven repository is cached between builds; tests run in "mvn verify", not here
FROM maven AS build-spring-modulith
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package -pl apps/spring-modulith -am

FROM maven AS build-quarkus-modulith
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package -pl apps/quarkus-modulith -am

FROM maven AS build-seed
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package -pl seed -am

FROM eclipse-temurin:25.0.5.1_2-jre@sha256:9d77fb5aea608a432ba5d27f56955e785b8f7f2f646672f702d1c662d4de556c AS seed
WORKDIR /seed
COPY --from=build-seed /src/seed/target/seed.jar seed.jar
ENTRYPOINT ["java", "-jar", "seed.jar"]

# V1: Spring Boot, JVM (executable fat jar)
FROM eclipse-temurin:25.0.5.1_2-jre@sha256:9d77fb5aea608a432ba5d27f56955e785b8f7f2f646672f702d1c662d4de556c AS app-spring-modulith
WORKDIR /app
COPY --from=build-spring-modulith /src/apps/spring-modulith/target/app-spring-modulith-*.jar app.jar
EXPOSE 8080
# heap relative to the container limit, so that the limit in docker-compose.yml is respected
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "-jar", "app.jar"]

# V3: Quarkus, JVM (fast-jar layout, the default packaging of Quarkus)
FROM eclipse-temurin:25.0.5.1_2-jre@sha256:9d77fb5aea608a432ba5d27f56955e785b8f7f2f646672f702d1c662d4de556c AS app-quarkus-modulith
WORKDIR /app
COPY --from=build-quarkus-modulith /src/apps/quarkus-modulith/target/quarkus-app/ ./
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "-jar", "quarkus-run.jar"]
