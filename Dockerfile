# ---------- 1) Build: compila e empacota com Maven + JDK 21 ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# ---------- 2) Execução: só o JRE e o .jar ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --create-home eventif
COPY --from=build /app/target/eventif.jar app.jar
USER eventif
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
