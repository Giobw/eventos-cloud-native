# ---------- Etapa 1: compilación ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---------- Etapa 2: imagen de ejecución ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /workspace/target/app.jar app.jar
RUN mkdir -p /app/data
ENV DB_PATH=/app/data/eventosdb
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
