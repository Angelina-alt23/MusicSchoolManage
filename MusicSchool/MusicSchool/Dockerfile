FROM maven:3.9-eclipse-temurin-21-jammy AS build
WORKDIR /source
COPY pom.xml .
COPY src ./src
RUN mvn -q package -DskipTests
FROM eclipse-temurin:21-jre-noble
WORKDIR /app
RUN useradd --system --uid 10001 music
COPY --from=build /source/target/musicschool.jar app.jar
USER music
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
