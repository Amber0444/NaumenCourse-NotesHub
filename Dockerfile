FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

COPY pom.xml ./
RUN mvn -B -ntp -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S noteshub \
    && adduser -S -G noteshub noteshub \
    && mkdir -p /app/data \
    && chown -R noteshub:noteshub /app

COPY --from=build --chown=noteshub:noteshub /build/target/NotesHub.jar /app/NotesHub.jar

USER noteshub
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
    CMD wget -q -O /dev/null http://localhost:8080/login || exit 1

ENTRYPOINT ["java", "-jar", "/app/NotesHub.jar"]
