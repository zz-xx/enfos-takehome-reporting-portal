# syntax=docker/dockerfile:1

# =============================================================================
# Stage 1 — build
#
# Carries a full JDK and Maven. Discarded once the jar is produced, so its size
# costs build time only, never image size.
# =============================================================================
FROM eclipse-temurin:21-jdk AS build

WORKDIR /build

# The wrapper and the POM come first, on their own, so that resolving
# dependencies becomes a layer keyed only on pom.xml. Editing a Java file then
# re-runs the compile but not the download of several hundred megabytes of
# Maven artifacts. Copying everything at once would make every source change a
# cold build.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

# chmod because a Windows checkout does not reliably carry the executable bit.
# The repository's .gitattributes separately forces LF endings on mvnw, without
# which it fails here with a misleading "no such file or directory".
RUN chmod +x mvnw && ./mvnw -B --no-transfer-progress dependency:go-offline

COPY src/ src/

# Tests run here deliberately: `package` executes all of them before producing
# the jar, so this image cannot exist built from code that fails its tests.
# `docker compose up --build` therefore doubles as a verification run.
RUN ./mvnw -B --no-transfer-progress clean package

# =============================================================================
# Stage 2 — runtime
#
# A JRE, one jar, and nothing else. Roughly 280 MB smaller than shipping the
# JDK, with correspondingly less attack surface; nothing at runtime compiles.
# Alpine is safe here because the application has no native dependencies.
# =============================================================================
FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

# Running as root inside a container is a habit worth not forming.
RUN addgroup -S app && adduser -S -G app app

COPY --from=build --chown=app:app /build/target/*.jar app.jar

USER app
EXPOSE 8080

# This is what makes the frontend's `depends_on: service_healthy` meaningful:
# the container exists well before Spring is listening, so waiting for
# "started" would still race. busybox wget ships with Alpine, so no extra
# package is needed. start-period covers JVM startup on a cold machine.
# 127.0.0.1 rather than localhost, for the same reason as the frontend: busybox
# wget prefers the ::1 that localhost also resolves to. The JVM happens to bind
# dual-stack so this one would work either way, but relying on that is a
# needless dependency on a default.
# start-interval polls every 2s during startup so the frontend's
# `depends_on: service_healthy` releases as soon as Spring is actually up,
# then drops to 30s so the check is not a recurring cost or a source of noise.
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --start-interval=2s --retries=3 \
    CMD wget -qO- http://127.0.0.1:8080/actuator/health > /dev/null 2>&1 || exit 1

# MaxRAMPercentage matters: without it the JVM sizes its heap against the
# host's total memory rather than the container's limit, which is the usual
# way containerised Java gets OOM-killed.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
