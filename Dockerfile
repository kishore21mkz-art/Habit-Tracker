# Stage 1: Build the Spring Boot JAR (bundles src/main/resources/static)
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && (./mvnw dependency:go-offline -B || true)

COPY src src
RUN ./mvnw clean package -DskipTests -B && mv target/*.jar target/app.jar

# Stage 2: Smaller runtime image
FROM eclipse-temurin:21-jre
WORKDIR /app

# Keep LocalDate.now() aligned to IST instead of container-default UTC
ENV TZ=Asia/Kolkata
ENV SPRING_PROFILES_ACTIVE=prod

COPY --from=build /app/target/app.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
