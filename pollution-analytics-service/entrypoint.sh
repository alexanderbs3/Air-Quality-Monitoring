#!/bin/bash
set -e

echo "=== Pollution Analytics Service - Startup ==="

echo "[1/3] Aguardando Kafka broker..."
while ! /usr/bin/nc -z kafka 29092 2>/dev/null; do
   echo "Tentando conectar ao Kafka:29092... (aguardando 5s)"
   sleep 5
done
echo "✓ Kafka disponível em kafka:29092"

echo "[2/3] Criando tópico raw-readings..."
/usr/bin/kafka-topics --bootstrap-server kafka:29092 \
    --create \
    --topic raw-readings \
    --partitions 6 \
    --replication-factor 1 \
    --if-not-exists || true

echo "[3/3] Aguardando propagação (15s)..."
sleep 15

echo "Iniciando aplicação Kafka Streams..."
exec java $JAVA_OPTS -jar /app/app.jar