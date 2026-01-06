# === STAGE 1: Build Stage ===
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

# Copy the pom.xml first to leverage Docker layer caching
COPY pom.xml .
COPY mvnw .
COPY .mvn .mvn/

# Copy Source Code
COPY src ./src

# Build the application
RUN ./mvnw package -DskipTests

# === STAGE 2: Runtime Stage ===
FROM eclipse-temurin:21-jre-alpine
WORKDIR /opt/app

# Copy the built JAR from the 'build' stage
COPY --from=build /app/target/*.jar app.jar

# Run as a non-root user (security best practice)
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

# Expose the default Spring Boot port
EXPOSE 8084

# Define the entry point for the application
ENTRYPOINT ["java", "-jar", "app.jar"]