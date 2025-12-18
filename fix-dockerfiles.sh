#!/bin/bash

# Função para criar Dockerfile
create_dockerfile() {
    local service=$1
    cat > ${service}/Dockerfile << EOF
FROM maven:3.9-eclipse-temurin-21-alpine AS builder
WORKDIR /build

# Copia pom.xml pai
COPY pom.xml .

# Copia TODOS os pom.xml dos módulos (Maven precisa deles)
COPY common/pom.xml common/
COPY sensor-registry-service/pom.xml sensor-registry-service/
COPY data-ingestion-service/pom.xml data-ingestion-service/
COPY pollution-analytics-service/pom.xml pollution-analytics-service/
COPY community-alert-service/pom.xml community-alert-service/

# Copia código fonte do common
COPY common/src common/src

# Copia código fonte do serviço atual
COPY ${service}/src ${service}/src

# Build (Maven agora consegue validar o pom.xml pai)
RUN mvn clean package -pl ${service} -am -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /build/${service}/target/${service}-1.0.0.jar /app/app.jar
RUN apk add --no-cache wget && addgroup -S spring && adduser -S spring -G spring
USER spring:spring
EXPOSE 8080
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"
ENTRYPOINT exec java \$JAVA_OPTS -jar /app/app.jar
EOF
}

# Criar Dockerfile para cada serviço
create_dockerfile "sensor-registry-service"
create_dockerfile "data-ingestion-service"
create_dockerfile "pollution-analytics-service"
create_dockerfile "community-alert-service"

echo "✅ Todos os Dockerfiles corrigidos!"
