FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml ./
COPY src ./src
# The shared contract is outside this build context: run the tests before building.
RUN mvn -q package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/quasar.jar ./
COPY --from=build /app/target/lib ./lib
USER nobody
ENV PORT=8080
CMD ["java", "-jar", "quasar.jar"]
