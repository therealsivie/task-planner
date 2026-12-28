# La build gira sulla piattaforma della macchina che compila: il risultato (jar o file statici)
# è lo stesso per amd64 e arm64, quindi solo l'immagine finale cambia per architettura.
FROM --platform=$BUILDPLATFORM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -q dependency:go-offline
COPY src src
RUN ./mvnw -q package -DskipTests

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 1001 planner && mkdir /data && chown planner /data
USER planner
WORKDIR /app
COPY --from=build /src/target/task-planner.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
