# Stage 1: Compile ChatServer.java with JDK 21
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /build
COPY ChatServer.java .
RUN javac ChatServer.java

# Stage 2: Minimal JRE runtime image
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Run as non-root user for security
RUN addgroup -S chat && adduser -S chat -G chat
COPY --from=builder /build/*.class /app/
USER chat

# Default port (override via PORT env var on Railway/Fly.io/Docker)
ENV PORT=7000
EXPOSE 7000

ENTRYPOINT ["java", "ChatServer"]
