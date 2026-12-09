# ---------------------------------------------------------------
# STAGE 1 - Build con Maven (JDK 21)
# ---------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Prima solo il pom: le dipendenze restano in cache finché il pom non cambia
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q clean package -DskipTests

# ---------------------------------------------------------------
# STAGE 2 - Runtime (solo JRE, immagine più leggera)
# ---------------------------------------------------------------
FROM eclipse-temurin:21-jre
WORKDIR /app

# Utente non root
RUN groupadd --system spring && useradd --system --gid spring spring
USER spring

COPY --from=build /app/target/*.jar app.jar

# Porta di application.yml (SERVER_PORT, predefinita 8082)
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
