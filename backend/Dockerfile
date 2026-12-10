# Stage 1: Build with Maven & Eclipse Temurin JDK 21
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B package -DskipTests

# Stage 2: Minimal non-root Java 21 JRE runtime
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S nightwatch && adduser -S nightwatch -G nightwatch
WORKDIR /app
COPY --from=builder /workspace/target/nightwatch-backend-*.jar app.jar
RUN chown nightwatch:nightwatch app.jar
USER nightwatch

EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --retries=5 --start-period=30s \
  CMD wget -q --spider http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
