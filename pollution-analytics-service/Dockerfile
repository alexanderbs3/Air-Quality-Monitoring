# Estágio 1: Build Maven
FROM maven:3.9-eclipse-temurin-21-alpine AS builder
WORKDIR /build

COPY pom.xml .
COPY common/pom.xml common/
COPY sensor-registry-service/pom.xml sensor-registry-service/
COPY data-ingestion-service/pom.xml data-ingestion-service/
COPY pollution-analytics-service/pom.xml pollution-analytics-service/
COPY community-alert-service/pom.xml community-alert-service/

RUN mkdir -p sensor-registry-service/src \
    data-ingestion-service/src \
    community-alert-service/src

COPY common/src common/src
COPY pollution-analytics-service/src pollution-analytics-service/src

RUN mvn clean package -pl pollution-analytics-service -am -DskipTests

# Estágio 2: Ferramentas Kafka
FROM confluentinc/cp-kafka:7.5.0 AS kafka-tools

# Estágio 3: Runtime
FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

RUN apt-get update && \
    apt-get install -y --no-install-recommends \
        bash \
        curl \
        netcat-openbsd && \
    apt-get clean && \
    rm -rf /var/lib/apt/lists/*

# Corrige link simbólico circular
RUN ln -sf /bin/nc.openbsd /usr/bin/nc

COPY --from=builder /build/pollution-analytics-service/target/pollution-analytics-service-1.0.0.jar /app/app.jar
COPY --from=kafka-tools /usr/bin/kafka-topics /usr/bin/kafka-topics
COPY --from=kafka-tools /usr/bin/kafka-run-class /usr/bin/kafka-run-class

RUN chmod +x /usr/bin/kafka-*

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"
EXPOSE 8083

RUN groupadd -r spring && useradd -r -g spring spring && chown -R spring:spring /app
USER spring:spring

COPY --chown=spring:spring pollution-analytics-service/entrypoint.sh /app/entrypoint.sh

ENTRYPOINT ["/app/entrypoint.sh"]