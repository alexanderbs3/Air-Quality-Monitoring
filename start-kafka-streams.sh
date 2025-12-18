#!/bin/bash

# Adiciona a lógica de espera robusta pelo tópico de entrada
echo "Waiting for Kafka topic raw-readings to be ready..."

# 9092 é a porta externa, mas 29092 é a porta INTERNA para comunicação inter-contêiner
/usr/bin/kafka-topics --bootstrap-server kafka:29092 --topic raw-readings --describe

while [ $? -ne 0 ]; do
  echo "Topic raw-readings not ready yet, sleeping 5s..."
  sleep 5
  /usr/bin/kafka-topics --bootstrap-server kafka:29092 --topic raw-readings --describe
done

echo "Raw-readings topic found! Starting application..."
exec java $JAVA_OPTS -jar /app/app.jar