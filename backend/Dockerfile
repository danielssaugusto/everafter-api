FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
RUN sh gradlew dependencies --no-daemon > /dev/null
COPY src src
RUN sh gradlew bootJar --no-daemon

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S everafter && adduser -S everafter -G everafter
WORKDIR /app
COPY --from=build /app/build/libs/everafter-api-1.0.0.jar app.jar
USER everafter
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
