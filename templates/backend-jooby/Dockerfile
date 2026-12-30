# Build from the generated project root:
#   docker build -f backend-jooby/Dockerfile -t app-backend .
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

COPY gradle gradle
COPY build-logic build-logic
COPY common common
COPY backend-core backend-core
COPY backend-jooby backend-jooby

WORKDIR /workspace/backend-jooby
RUN chmod +x ./gradlew && ./gradlew shadowJar --no-daemon

FROM eclipse-temurin:21-jre-alpine AS runtime
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app

COPY --from=build /workspace/backend-jooby/build/libs/*-all.jar /app/app.jar
RUN chown app:app /app/app.jar

USER app
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=15s --retries=3 \
  CMD wget -q --spider http://127.0.0.1:8080/health/live || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
