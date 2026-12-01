FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /build
COPY backend/pom.xml .
COPY backend/src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:17-jre

WORKDIR /app
COPY --from=build /build/target/backend-0.0.1-SNAPSHOT.jar /app/app.jar
COPY frontend /app/frontend

ENV DESCANSO_FRONTEND=/app/frontend
ENV DESCANSO_HOST=0.0.0.0
ENV DESCANSO_SECURE_COOKIE=true
ENV PORT=10000
ENV TZ=America/Lima

EXPOSE 10000

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
