# syntax=docker/dockerfile:1.7
# =====================================================================================
# TechVantageSolutions Banking - transaction-api container image
# Multi-stage build: stage 1 compiles with Maven + JDK, stage 2 runs on a minimal JRE.
# Every instruction is explained in documentation/12-DOCKERFILE-EXPLAINED.md
# Requires BuildKit (default since Docker 23). Build:
#   docker build -t banking/transaction-api:local \
#     --build-arg APP_VERSION=1.0.0 --build-arg GIT_COMMIT=$(git rev-parse --short HEAD) .
# =====================================================================================

# Versioned base images (override with --build-arg when Trivy reports fixed CVEs).
# For production, additionally pin by digest: maven:3.9.9-eclipse-temurin-21-alpine@sha256:<digest>
ARG MAVEN_IMAGE=maven:3.9.9-eclipse-temurin-21-alpine
ARG RUNTIME_IMAGE=eclipse-temurin:21.0.7_6-jre-alpine

# ---------------------------------------------------------------- stage 1: build
FROM ${MAVEN_IMAGE} AS build
WORKDIR /workspace

# Copy ONLY the pom first: the dependency layer is re-used until pom.xml changes.
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -DskipTests dependency:go-offline

# Now the sources. Tests already ran in the workflow step "04 Unit tests", so they are skipped here.
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q -DskipTests package && \
    java -Djarmode=tools -jar target/banking-transaction-api.jar extract --layers --launcher \
         --destination target/extracted

# ---------------------------------------------------------------- stage 2: runtime
FROM ${RUNTIME_IMAGE} AS runtime

ARG APP_VERSION=1.0.0
ARG GIT_COMMIT=unknown
ARG BUILD_DATE=unknown

# OCI image labels: traceability from a running Pod back to the exact commit and build.
LABEL org.opencontainers.image.title="banking-transaction-api" \
      org.opencontainers.image.description="TechVantageSolutions training - Transaction API (synthetic data)" \
      org.opencontainers.image.vendor="TechVantageSolutions" \
      org.opencontainers.image.version="${APP_VERSION}" \
      org.opencontainers.image.revision="${GIT_COMMIT}" \
      org.opencontainers.image.created="${BUILD_DATE}" \
      org.opencontainers.image.licenses="Proprietary-Training"

# Dedicated unprivileged user with a fixed UID (matches runAsUser in the Helm chart).
RUN addgroup -S -g 10001 banking && \
    adduser -S -D -H -u 10001 -G banking -s /sbin/nologin banking

WORKDIR /app

# Spring Boot layers, least-frequently-changed first, for maximum layer re-use.
# Files stay owned by root (read-only for the app user) so a compromised process cannot modify the code.
COPY --from=build /workspace/target/extracted/dependencies/ ./
COPY --from=build /workspace/target/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/target/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/target/extracted/application/ ./

# Container-aware JVM: size heap from the cgroup memory limit, exit (and get restarted) on OOM.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError -Djava.io.tmpdir=/tmp" \
    SERVER_PORT=8083

USER 10001:10001
EXPOSE 8083

# Exec form: java is PID 1 and receives SIGTERM directly for graceful shutdown.
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
