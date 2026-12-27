FROM eclipse-temurin:21-jdk AS build
WORKDIR /build
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
# The cache keeps downloaded libraries between builds
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q package -DskipTests

FROM eclipse-temurin:21-jre
RUN useradd --system animelist
USER animelist
COPY --from=build /build/target/*.war /app.war
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.war"]
