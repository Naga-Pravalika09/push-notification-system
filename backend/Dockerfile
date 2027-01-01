
# ========================================
# Stage 1: Build Spring Boot Application
# ========================================
FROM eclipse-temurin:25-jdk AS builder

WORKDIR /app

# Copy Maven wrapper and project configuration
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .

# Ensure Maven wrapper is executable
RUN chmod +x mvnw

# Download dependencies
RUN ./mvnw -B dependency:go-offline

# Copy application source
COPY src ./src

# Build application
RUN ./mvnw -B clean package -DskipTests


# ========================================
# Stage 2: Production Runtime
# ========================================
FROM eclipse-temurin:25-jre

WORKDIR /app

# Create non-root application user
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 10001 appuser

# Copy packaged application
COPY --from=builder /app/target/*.jar app.jar

# Set ownership
RUN chown appuser:appuser app.jar

USER appuser

# Backend port
EXPOSE 8081

# Start Spring Boot application
ENTRYPOINT ["java", "-jar", "app.jar"]
