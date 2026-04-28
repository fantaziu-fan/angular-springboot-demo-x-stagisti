# --- Stage 1: build ---
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy POM first to leverage layer caching for dependency downloads
COPY pom.xml .
RUN mvn dependency:go-offline -q

# Copy source and build, skipping tests
COPY src ./src
RUN mvn package -q -DskipTests

# --- Stage 2: runtime ---
FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

# Create a non-root user for security
RUN addgroup -S trivia && adduser -S trivia -G trivia

# Copy the fat JAR produced by spring-boot-maven-plugin
COPY --from=build /app/target/*.jar app.jar

# trivia.db is created by DatabaseSeeder at first boot.
# Mount a volume at /app/data to persist it across container restarts.
RUN mkdir -p /app/data && chown trivia:trivia /app/data

USER trivia

EXPOSE 5400

ENV SERVER_PORT=5400

# Use exec form for proper signal handling in containers.
CMD ["java", "-jar", "app.jar", "--server.port=5400", "--spring.datasource.url=jdbc:sqlite:/app/data/trivia.db"]
