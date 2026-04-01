# Stage 1: Build the application
FROM eclipse-temurin:17-jdk-alpine AS build

# Set working directory
WORKDIR /app

# Copy Maven wrapper and pom.xml
COPY mvnw .
COPY .mvn .mvn
COPY pom.xml .

# Make Maven wrapper executable
RUN chmod +x mvnw

# Download dependencies (this layer is cached if dependencies don't change)
RUN ./mvnw dependency:go-offline -B

# Copy source code
COPY src ./src

# Build the application
RUN ./mvnw clean package -DskipTests -B

# Stage 2: Create the runtime image
FROM eclipse-temurin:17-jre-alpine

# Install wget for healthcheck (not included in jre-alpine by default)
RUN apk add --no-cache wget

# Create a non-root user for security
RUN addgroup -S spring && adduser -S spring -G spring

# Set working directory
WORKDIR /app

# Copy the JAR file from the build stage
COPY --from=build /app/target/leave-service-0.0.1-SNAPSHOT.jar app.jar

# Change ownership to the non-root user
RUN chown spring:spring app.jar

# Switch to non-root user
USER spring:spring

# Expose the application port
EXPOSE 8084

# Set environment variables
ENV SPRING_DATASOURCE_URL=jdbc:postgresql://postgres-leave:5432/leave_db \
    SPRING_DATASOURCE_USERNAME=postgres \
    SPRING_DATASOURCE_PASSWORD=postgres \
    SPRING_DATA_REDIS_HOST=redis-leave \
    SPRING_DATA_REDIS_PORT=6379 \
    SPRING_KAFKA_BOOTSTRAP_SERVERS=shared-kafka:9094 \
    SERVER_PORT=8084

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]