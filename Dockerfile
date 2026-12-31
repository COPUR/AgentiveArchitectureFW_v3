# syntax=docker/dockerfile:1.7
# Multi-stage non-root build for AgentiveArchitectureFW_v3
# Compiles native Java 25 LTS bytecode (--release 25, major version 69) on Spring Boot 4.1.x (Spring Framework 7).

ARG BUILD_IMAGE=maven:3.9-eclipse-temurin-25-alpine@sha256:781f1da87cd3d142e66e47cc149c4582a652fb7f574648206d1e956170c0dc90
ARG RUNTIME_IMAGE=eclipse-temurin:25-jre-alpine@sha256:69c2a26e9894016e274c880fa542956d005b3755f84db765145185e87405bd89

FROM ${BUILD_IMAGE} AS builder
WORKDIR /workspace

COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q -DskipTests package

FROM ${RUNTIME_IMAGE} AS runtime
WORKDIR /app

# Create dedicated non-root runtime user (OpenShift / Kubernetes restricted SCC compatible)
RUN addgroup -S -g 10001 xbank \
    && adduser -S -u 10001 -G xbank -h /app xbank \
    && mkdir -p /app/data/agent-memory \
    && chown -R 10001:10001 /app

COPY --from=builder --chown=10001:10001 /workspace/target/harness-*.jar /app/app.jar

USER 10001:10001
EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=openshift \
    JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"

HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
    CMD wget -q -O /dev/null http://127.0.0.1:8080/health/live || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
