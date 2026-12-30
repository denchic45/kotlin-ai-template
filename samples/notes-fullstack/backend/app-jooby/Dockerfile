# Build from samples/notes-fullstack/:
#   docker build -f backend/app-jooby/Dockerfile -t notes-backend-jooby .
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

COPY common common
COPY backend backend

WORKDIR /workspace/backend
RUN chmod +x ./gradlew && ./gradlew :app-jooby:shadowJar --no-daemon

FROM eclipse-temurin:21-jre-alpine AS runtime
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app

COPY --from=build /workspace/backend/app-jooby/build/libs/app-backend-all.jar /app/app.jar
RUN mkdir -p /app/data/storage && chown -R app:app /app

USER app
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=15s --retries=3 \
  CMD wget -q --spider http://127.0.0.1:8080/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
