# 🌍 Air Quality Monitoring System

Sistema distribuído de monitoramento de qualidade do ar em tempo real, construído com arquitetura de microserviços, mensageria via MQTT/Kafka e alertas push via Firebase Cloud Messaging.

## 📋 Índice

- [Visão Geral](#-visão-geral)
- [Arquitetura](#-arquitetura)
- [Tecnologias](#-tecnologias)
- [Pré-requisitos](#-pré-requisitos)
- [Instalação e Configuração](#-instalação-e-configuração)
- [Executando o Sistema](#-executando-o-sistema)
- [Estrutura do Projeto](#-estrutura-do-projeto)
- [APIs Disponíveis](#-apis-disponíveis)
- [Fluxo de Dados](#-fluxo-de-dados)
- [Monitoramento](#-monitoramento)
- [Troubleshooting](#-troubleshooting)
- [Contribuindo](#-contribuindo)

---

## 🎯 Visão Geral

O **Air Quality Monitoring System** é uma plataforma completa para:

- **Registro de sensores IoT** com geolocalização
- **Ingestão de dados** via protocolo MQTT
- **Análise em tempo real** de picos de poluição usando Kafka Streams
- **Alertas inteligentes** para comunidades via WebSocket e Firebase Push Notifications

### Casos de Uso

- Monitoramento ambiental urbano
- Sistemas de alerta precoce de poluição
- Dashboards públicos de qualidade do ar
- Integração com apps móveis para notificações push

---

## 🏗️ Arquitetura

```
┌─────────────────┐
│  Sensores IoT   │ (MQTT)
└────────┬────────┘
         │
         v
┌─────────────────────────────────────────────────────────────┐
│                    MQTT Broker (Mosquitto)                  │
└────────────────────────────┬────────────────────────────────┘
                             │
                             v
┌─────────────────────────────────────────────────────────────┐
│            Data Ingestion Service (Spring Boot)             │
│  • Consome mensagens MQTT                                   │
│  • Valida e enriquece dados                                 │
│  • Publica no Kafka (raw-readings)                          │
└────────────────────────────┬────────────────────────────────┘
                             │
                             v
┌─────────────────────────────────────────────────────────────┐
│                 Apache Kafka (+ Zookeeper)                  │
│  Topics: raw-readings, pollution-spikes                     │
└──────────┬──────────────────────────────────────────────────┘
           │                                       │
           v                                       v
┌──────────────────────────┐      ┌───────────────────────────┐
│ Pollution Analytics      │      │ Community Alert Service   │
│ Service (Kafka Streams)  │      │ (Spring Boot)             │
│ • Detecta picos PM2.5    │──────│ • Consome picos           │
│ • Calcula médias móveis  │      │ • Envia WebSocket         │
│ • Publica eventos        │      │ • Push via Firebase       │
└──────────────────────────┘      └───────────────────────────┘
           │
           v
┌─────────────────────────────────────────────────────────────┐
│           Sensor Registry Service (Spring Boot)             │
│  • CRUD de sensores                                         │
│  • MySQL para persistência                                  │
└─────────────────────────────────────────────────────────────┘
```

### Microserviços

| Serviço | Porta | Responsabilidade |
|---------|-------|------------------|
| **sensor-registry-service** | 8081 | Gerenciamento de sensores (CRUD) |
| **data-ingestion-service** | 8082 | Gateway MQTT → Kafka |
| **pollution-analytics-service** | 8083 | Stream processing e detecção de picos |
| **community-alert-service** | 8084 | Distribuição de alertas (WebSocket + FCM) |

---

## 🛠️ Tecnologias

### Backend
- **Java 21** + **Spring Boot 3.x**
- **Apache Kafka** (mensageria assíncrona)
- **Kafka Streams** (processamento em tempo real)
- **Eclipse Mosquitto** (broker MQTT)
- **MySQL 8.0** (persistência)
- **Redis** (cache)
- **Firebase Cloud Messaging** (push notifications)

### Infraestrutura
- **Docker** + **Docker Compose**
- **Maven** (multi-módulo)
- **Lombok** (redução de boilerplate)

---

## ✅ Pré-requisitos

- **Docker** 24.x ou superior
- **Docker Compose** 2.x ou superior
- **Maven** 3.9+ (apenas para build local sem Docker)
- **Java 21** (apenas para desenvolvimento local)

### Credenciais Firebase (obrigatório)

Este projeto usa Firebase Cloud Messaging para push notifications. Você precisa:

1. Criar um projeto no [Firebase Console](https://console.firebase.google.com/)
2. Gerar uma chave de conta de serviço:
    - Acesse **Project Settings** → **Service Accounts**
    - Clique em **Generate New Private Key**
3. Salvar o arquivo JSON como `firebase-credentials.json` na **raiz do projeto**

---

## 📦 Instalação e Configuração

### 1. Clone o Repositório

```bash
git clone https://github.com/seu-usuario/air-quality-system.git
cd air-quality-system
```

### 2. Configure as Credenciais Firebase

Certifique-se de que o arquivo `firebase-credentials.json` está na raiz do projeto:

```bash
ls -la firebase-credentials.json
# Deve retornar: -rw-r--r-- ... firebase-credentials.json
```

### 3. Estrutura de Diretórios Esperada

```
air-quality-system/
├── common/                          # Módulo compartilhado
├── sensor-registry-service/
├── data-ingestion-service/
├── pollution-analytics-service/
├── community-alert-service/
├── docker-compose.yml
├── firebase-credentials.json        ⚠️ OBRIGATÓRIO
├── mosquitto.conf
└── pom.xml                          # POM pai
```

---

## 🚀 Executando o Sistema

### Opção 1: Docker Compose (Recomendado)

```bash
# Build e inicialização completa
docker-compose up --build -d

# Verificar logs
docker-compose logs -f

# Parar todos os serviços
docker-compose down

# Limpar volumes (⚠️ apaga dados do MySQL/Kafka)
docker-compose down -v
```

### Opção 2: Build Local + Docker para Infraestrutura

```bash
# Build dos JARs
mvn clean package -DskipTests

# Subir apenas infraestrutura (MySQL, Kafka, etc)
docker-compose up mysql kafka zookeeper mqtt-broker redis -d

# Executar serviços localmente
cd sensor-registry-service && mvn spring-boot:run
cd data-ingestion-service && mvn spring-boot:run
# ... e assim por diante
```

---

## 📂 Estrutura do Projeto

```
├── common/                                # Módulo compartilhado
│   └── src/main/java/br/airquality/common/
│       ├── SensorReading.java             # DTO de leitura do sensor
│       ├── PollutionSpikeEvent.java       # Evento de pico detectado
│       ├── AlertNotification.java         # DTO de alerta
│       └── kafka/
│           ├── KafkaTopics.java           # Constantes de tópicos
│           └── RawReadingProducer.java    # Producer reutilizável
│
├── sensor-registry-service/               # Microserviço 1
│   ├── src/main/java/.../
│   │   ├── controller/SensorController.java
│   │   ├── model/Sensor.java
│   │   └── repository/SensorRepository.java
│   └── src/main/resources/application.yml
│
├── data-ingestion-service/                # Microserviço 2
│   ├── src/main/java/.../
│   │   ├── mqtt/MqttGateway.java          # Cliente MQTT
│   │   └── config/KafkaProducerConfig.java
│   └── src/main/resources/application.yml
│
├── pollution-analytics-service/           # Microserviço 3
│   ├── src/main/java/.../
│   │   └── stream/PollutionSpikeTopology.java  # Kafka Streams
│   └── src/main/resources/application.yml
│
└── community-alert-service/               # Microserviço 4
    ├── src/main/java/.../
    │   ├── consumer/SpikeConsumer.java
    │   ├── service/AlertService.java      # Lógica de rate-limit
    │   └── config/
    │       ├── FirebaseConfig.java
    │       └── WebSocketConfig.java
    └── src/main/resources/application.yml
```

---

## 🔌 APIs Disponíveis

### Sensor Registry Service (Port 8081)

#### Registrar Novo Sensor
```http
POST http://localhost:8081/api/v1/sensors
Content-Type: application/json

{
  "ownerId": "user-123",
  "latitude": -12.9714,
  "longitude": -38.5014
}
```

**Resposta:**
```json
{
  "id": "a3f2c8e1-...",
  "ownerId": "user-123",
  "latitude": -12.9714,
  "longitude": -38.5014,
  "registeredAt": "2025-12-15T10:30:00Z",
  "active": true
}
```

#### Consultar Sensor
```http
GET http://localhost:8081/api/v1/sensors/{id}
```

---

### Data Ingestion (via MQTT)

Os sensores publicam dados no broker MQTT:

```bash
# Simular envio de leitura
mosquitto_pub -h localhost -p 1883 \
  -t "sensors/sensor-001/readings" \
  -m '{
    "sensorId": "sensor-001",
    "pm25": 85.3,
    "pm10": 120.5,
    "temperature": 28.4,
    "humidity": 65.2,
    "latitude": -12.9714,
    "longitude": -38.5014
  }'
```

**Tópico MQTT:** `sensors/{sensorId}/readings`

---

### Community Alert Service (WebSocket)

```javascript
// Conectar ao WebSocket
const socket = new SockJS('http://localhost:8084/ws-alerts');
const stompClient = Stomp.over(socket);

stompClient.connect({}, () => {
  stompClient.subscribe('/topic/alerts', (message) => {
    const alert = JSON.parse(message.body);
    console.log('Novo alerta:', alert);
  });
});
```

---

## 🔄 Fluxo de Dados

### 1. Sensor → MQTT → Kafka

```
Sensor IoT
   │
   │ (MQTT: sensors/+/readings)
   v
Mosquitto Broker
   │
   │ (Gateway MQTT consome)
   v
Data Ingestion Service
   │
   │ (Kafka Producer)
   v
Tópico: raw-readings
```

### 2. Kafka Streams → Detecção de Picos

```
Tópico: raw-readings
   │
   │ (Kafka Streams processa)
   v
Pollution Analytics Service
   │
   ├─ Calcula média móvel (1h)
   ├─ Compara PM2.5 atual vs baseline
   └─ Se pico > threshold:
        │
        v
   Tópico: pollution-spikes
```

### 3. Alertas → WebSocket + Firebase

```
Tópico: pollution-spikes
   │
   │ (Consumer Kafka)
   v
Community Alert Service
   │
   ├─ Rate-limit por região (5 min)
   ├─ Envia WebSocket (/topic/alerts)
   └─ Push Firebase (tópico: air-quality-alerts)
```

---

## 📊 Monitoramento

### Kafka UI (Port 8080)

Acesse: **http://localhost:8080**

- Visualize tópicos, mensagens e consumers
- Monitor de lag e partições
- Gerenciamento de brokers

### Healthchecks

Todos os serviços possuem endpoints de health:

```bash
# Sensor Registry
curl http://localhost:8081/actuator/health

# Data Ingestion
curl http://localhost:8082/actuator/health

# Pollution Analytics
curl http://localhost:8083/actuator/health

# Community Alert
curl http://localhost:8084/actuator/health
```

### Logs

```bash
# Logs de um serviço específico
docker-compose logs -f sensor-registry-service

# Logs de toda a stack
docker-compose logs -f

# Logs do Kafka
docker-compose logs -f kafka
```

---

## 🐛 Troubleshooting

### Erro: "Connection refused" ao conectar no MySQL

**Causa:** O serviço ainda não terminou de inicializar.

**Solução:**
```bash
# Verificar status dos healthchecks
docker-compose ps

# Aguardar até todos estarem "healthy"
# Reiniciar serviços que falharam
docker-compose restart sensor-registry-service
```

---

### Erro: "Topic does not exist"

**Causa:** Kafka ainda não criou os tópicos automaticamente.

**Solução:**
```bash
# Criar tópicos manualmente
docker exec -it kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic raw-readings \
  --partitions 3 \
  --replication-factor 1

docker exec -it kafka kafka-topics --create \
  --bootstrap-server localhost:9092 \
  --topic pollution-spikes \
  --partitions 3 \
  --replication-factor 1
```

---

### Erro: Firebase "Failed to get credentials"

**Causa:** Arquivo `firebase-credentials.json` não foi encontrado.

**Verificação:**
```bash
# Conferir se o arquivo existe
ls -l firebase-credentials.json

# Verificar se está montado no container
docker exec -it community-alert-service ls -l /app/key.json
```

**Solução:** Certifique-se de que o arquivo está na raiz do projeto antes de executar `docker-compose up`.

---

### MQTT não recebe mensagens

**Verificação:**
```bash
# Testar conexão MQTT
mosquitto_sub -h localhost -p 1883 -t "sensors/+/readings" -v

# Enviar mensagem de teste
mosquitto_pub -h localhost -p 1883 \
  -t "sensors/test/readings" \
  -m '{"sensorId":"test","pm25":50}'
```

---

### Kafka Streams não processa mensagens

**Diagnóstico:**
```bash
# Verificar se há mensagens no tópico
docker exec -it kafka kafka-console-consumer \
  --bootstrap-server localhost:9092 \
  --topic raw-readings \
  --from-beginning

# Verificar state stores
docker exec -it pollution-analytics-service \
  ls -l /tmp/kafka-streams
```

---

## 🤝 Contribuindo

Contribuições são bem-vindas! Para mudanças importantes:

1. Fork o projeto
2. Crie uma branch para sua feature (`git checkout -b feature/nova-funcionalidade`)
3. Commit suas mudanças (`git commit -m 'Adiciona nova funcionalidade'`)
4. Push para a branch (`git push origin feature/nova-funcionalidade`)
5. Abra um Pull Request

### Padrões de Código

- Seguir convenções Java/Spring Boot
- Usar Lombok para reduzir boilerplate
- Documentar APIs com comentários JavaDoc
- Testes unitários com JUnit 5

---

## 📄 Licença

Este projeto está sob a licença MIT. Veja o arquivo `LICENSE` para mais detalhes.

---

## 👥 Autores

- **Alexander Costa** - *Desenvolvimento inicial* - https://github.com/alexanderbs3

---

## 🙏 Agradecimentos

- Spring Boot Team
- Apache Kafka Community
- Eclipse Mosquitto Project
- Firebase Team
# Air-Quality-Monitoring
