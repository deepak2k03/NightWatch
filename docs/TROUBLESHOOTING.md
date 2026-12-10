# NightWatch — Troubleshooting Guide

Documented resolutions for real platform, Docker Desktop, Cassandra, Ollama, and Spring Boot behaviors observed in this repository:

## 1. Docker Desktop 29.x + Testcontainers Failure (`Could not find a valid Docker environment`)
- **Symptom:** Maven Testcontainers tests fail against Docker Desktop 29.x reporting Docker API version compatibility errors.
- **Resolution:** [`backend/src/test/resources/docker-java.properties`](../backend/src/test/resources/docker-java.properties) pins `api.version=1.44`, and [`scripts/run-tests.ps1`](../scripts/run-tests.ps1) passes `-e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal` with `-DforkCount=0` inside `maven:3.9.9-eclipse-temurin-21-alpine`.

## 2. Alpine `wget` Container Healthchecks Failing Against `localhost`
- **Symptom:** BusyBox `wget http://localhost:8080/...` returns connection refused even when the service is listening.
- **Cause:** Alpine BusyBox `wget` resolves `localhost` to IPv6 `::1` first while containers bind IPv4.
- **Resolution:** All Alpine container healthchecks (`java-backend`, `frontend`, `demo-nginx`) probe `http://127.0.0.1:...`.

## 3. Java Backend `/actuator/health` Returning `503 DOWN` With Empty `SMTP_HOST`
- **Symptom:** Spring Boot Actuator reports `DOWN` when `spring-boot-starter-mail` is on the classpath and `SMTP_HOST` is empty in local dev.
- **Cause:** Defining `spring.mail.host: ${SMTP_HOST:}` triggers `MailHealthIndicator` to attempt connecting to `localhost:25`.
- **Resolution:** [`backend/src/main/resources/application.yml`](../backend/src/main/resources/application.yml) sets `management.health.mail.enabled: false` so optional SMTP never fails core backend liveness/readiness.

## 4. Slow CPU Ollama Inference Causing AI Timeout / Escalation
- **Symptom:** Incident transitions to `ESCALATED` with `ReadTimeout` during heavy concurrent builds.
- **Cause:** Local host CPU inference (`qwen3:4b`) typically requires `20–100s` depending on concurrent host load.
- **Resolution:** Align timeouts so `OLLAMA_REQUEST_TIMEOUT_SECONDS` (`120s`) < `AI_SERVICE_TIMEOUT_MS` (`130000ms`) < Cassandra lease `lease-duration-seconds` (`180s`), or switch `OLLAMA_MODEL` to a smaller model such as `llama3.2:1b` for RAM/CPU-constrained machines.

## 5. `C:\` Drive Space Exhaustion on Windows Docker Desktop
- **Resolution:** Move Docker Desktop virtual disk data to `E:\DockerData` and configure `PIP_CACHE_DIR=E:\DevCache\pip` and `npm_config_cache=E:\DevCache\npm` before running large builds or tests.
