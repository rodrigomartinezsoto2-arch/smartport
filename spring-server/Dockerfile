# ── Etapa de build: compila el jar con Maven ──
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# Cachea dependencias: primero el pom, luego el código
COPY pom.xml .
RUN mvn -q -e -B dependency:go-offline
COPY src ./src
RUN mvn -q -e -B clean package -DskipTests

# ── Etapa de runtime: solo el JRE + el jar ──
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/smartport-api-1.0.0.jar app.jar
EXPOSE 4000
ENTRYPOINT ["java", "-jar", "app.jar"]
