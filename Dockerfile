FROM maven:3.9.11-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -B -ntp package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /build/target/shelfsense-0.1.0.jar /app/store.jar
USER 10001:10001
ENV SPRING_PROFILES_ACTIVE=prod \
    SERVER_FORWARD_HEADERS_STRATEGY=framework \
    STORE_REGISTRATION=false
EXPOSE 8080
ENTRYPOINT ["sh","-c","exec java -XX:MaxRAMPercentage=60 -jar /app/store.jar --server.port=${PORT:-8080}"]
