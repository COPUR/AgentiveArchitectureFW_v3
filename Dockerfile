# syntax=docker/dockerfile:1.7
# Multi-stage non-root build for AgentiveArchitectureFW_v3
# Compiles Java 21 LTS bytecode (Spring Boot 3.2.3 ASM compatibility) and runs on JDK 26 / Java 21+ compatible JRE.

ARG BUILD_IMAGE=maven:3.9.9-eclipse-temurin-21-alpine
ARG RUNTIME_IMAGE=eclipse-temurin:21-jre-alpine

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
