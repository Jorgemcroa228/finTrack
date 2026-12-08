# Backend image for any container platform (Railway, Azure, ...).
# Build stage: compile and package with Maven (tests run in CI / locally, not here).
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# Run stage: only the JRE and the jar, as a non-root user.
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --uid 1001 fintrack
COPY --from=build /app/target/*.jar app.jar
USER fintrack
# The platform sets PORT; 3000 locally (server.port=${PORT:3000}).
EXPOSE 3000
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
