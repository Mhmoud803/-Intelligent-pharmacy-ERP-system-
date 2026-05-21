# Stage 1: Build the Application
FROM maven:3.9.6-eclipse-temurin-21-alpine AS builder
WORKDIR /app

# Copy the parent pom and module directories
COPY pom.xml .
COPY shared/ shared/
COPY erp-backend/ erp-backend/

# Build the backend (this will compile 'shared' first then 'erp-backend')
RUN mvn clean package -DskipTests

# Stage 2: Minimal Runtime Environment
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Copy the compiled jar from the builder stage
COPY --from=builder /app/erp-backend/target/erp-backend-1.0.0.jar app.jar

# Expose the default Spring Boot port
EXPOSE 8080

# Run the application
ENTRYPOINT ["java", "-jar", "app.jar"]
