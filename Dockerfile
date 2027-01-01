FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S ticketstream && adduser -S ticketstream -G ticketstream
COPY --from=build /app/target/*.jar app.jar
USER ticketstream
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
