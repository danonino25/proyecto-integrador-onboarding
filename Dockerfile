# ---------- Etapa 1: compilar el backend con Maven + JDK 21 ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -q -DskipTests package

# ---------- Etapa 2: imagen ligera solo con el JRE ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/onboarding-0.0.1-SNAPSHOT.jar app.jar
# Perfil de la nube: PostgreSQL (Supabase). Render inyecta PORT y las variables de BD.
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
