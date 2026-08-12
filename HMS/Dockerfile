# --- Build stage ---
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
COPY public ./public
RUN mvn clean package -DskipTests

# --- Run stage ---
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# application.properties points static-locations at file:./public/ (not just
# classpath), so the public folder must exist next to the jar at runtime too.
COPY public ./public
EXPOSE 3000
ENTRYPOINT ["java", "-jar", "app.jar"]
