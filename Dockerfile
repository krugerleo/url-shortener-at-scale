# Build stage: compiles with JDK 21 and downloads dependencies before copying the code.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
# The execute bit does not survive a clone on Windows; set it before running.
RUN chmod +x mvnw && ./mvnw -q -DskipTests dependency:go-offline
COPY src src
RUN ./mvnw -q -DskipTests package

# Final stage: slim JRE, non-root user, and curl for the Compose health check.
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && useradd -r -u 1001 lab
COPY --from=build /app/target/*.jar app.jar
USER lab
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
