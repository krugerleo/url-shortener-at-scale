# Estágio de build: compila com JDK 21 e baixa dependências antes de copiar o código.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
# O bit de execução não sobrevive a um clone no Windows; garanta antes de rodar.
RUN chmod +x mvnw && ./mvnw -q -DskipTests dependency:go-offline
COPY src src
RUN ./mvnw -q -DskipTests package

# Estágio final: JRE enxuto, usuário non-root e curl para o healthcheck do compose.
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
