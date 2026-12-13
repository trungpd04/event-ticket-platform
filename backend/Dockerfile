# Stage 1: Build
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app

COPY pom.xml ./
RUN --mount=type=cache,target=/root/.m2 \
    for attempt in 1 2 3 4; do \
      mvn dependency:go-offline -B && break; \
      if [ "$attempt" -eq 4 ]; then exit 1; fi; \
      delay=$((attempt * 15)); \
      echo "Maven Central request failed; retrying in ${delay}s (attempt ${attempt}/4)"; \
      sleep "$delay"; \
    done

COPY src ./src
RUN --mount=type=cache,target=/root/.m2 \
    mvn clean package -DskipTests

# Stage 2: Run
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Install netcat for the entrypoint wait loop
RUN apk add --no-cache netcat-openbsd

COPY --from=builder /app/target/*.jar app.jar
COPY docker-entrypoint.sh /usr/local/bin/docker-entrypoint.sh
RUN chmod +x /usr/local/bin/docker-entrypoint.sh

EXPOSE 8080

ENTRYPOINT ["/usr/local/bin/docker-entrypoint.sh"]
CMD ["java", "-jar", "app.jar"]
