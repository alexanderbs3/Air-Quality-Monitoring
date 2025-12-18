FROM maven:3.9-eclipse-temurin-21-alpine AS builder
WORKDIR /build

COPY pom.xml .
COPY common/pom.xml common/
COPY sensor-registry-service/pom.xml sensor-registry-service/
COPY data-ingestion-service/pom.xml data-ingestion-service/
COPY pollution-analytics-service/pom.xml pollution-analytics-service/
COPY community-alert-service/pom.xml community-alert-service/

COPY common/src common/src
COPY community-alert-service/src community-alert-service/src

RUN mvn clean package -pl community-alert-service -am -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /build/community-alert-service/target/community-alert-service-1.0.0.jar /app/app.jar
RUN apk add --no-cache wget && addgroup -S spring && adduser -S spring -G spring
USER spring:spring
EXPOSE 8080
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"
ENTRYPOINT exec java $JAVA_OPTS -jar /app/app.jar
