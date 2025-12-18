package br.airquality.mqtt;


import br.airquality.common.SensorReading;
import br.airquality.common.kafka.RawReadingProducer;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.*;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
@Slf4j
@RequiredArgsConstructor
public class  MqttGateway implements MqttCallback {

    private final RawReadingProducer producer;
    private final ObjectMapper mapper = new ObjectMapper();

    // Injetando as variáveis do ambiente Docker Compose
    @Value("${mqtt.broker.host:mqtt-broker}")
    private String mqttHost;

    @Value("${mqtt.broker.port:1883}")
    private String mqttPort;

    private MqttClient client;


    @PostConstruct
    public void connect() throws MqttException {

        // 1. Constrói a URL usando as variáveis injetadas
        String brokerUrl = "tcp://" + mqttHost + ":" + mqttPort;

        // 2. Cria um Client ID único e dinâmico
        String clientId = "ingestion-service-" + UUID.randomUUID().toString();

        // 3. Usa MemoryPersistence para evitar falhas de permissão de arquivo
        client = new MqttClient(brokerUrl, clientId, new MemoryPersistence());

        String subscriptionTopic = "sensors/+/readings";// Tópico com wildcard

        client.setCallback(this);
        client.connect();
        client.subscribe(subscriptionTopic); // O Paho aceita wildcards no subscribe

        // CORREÇÃO: Usar a string do tópico diretamente no log
        log.info("MQTT Gateway conectado e subscrito em {}", subscriptionTopic);
    }

    @PreDestroy
    public void disconnect() throws MqttException {
        if (client != null) {
            client.disconnect();
            log.info("MQTT Gateway desconectado");
        }
    }

    @Override
    public void connectionLost(Throwable throwable) {
        log.error("Conexão MQTT perdida. Causa: {}", throwable.getMessage());
    }

    @Override
    public void messageArrived(String topic, MqttMessage message) throws Exception {
        try {
            String payload = new String(message.getPayload());
            log.info("Mensagem recebida no tópico {}: {}", topic, payload);

            // Deserializa o JSON
            SensorReading reading = mapper.readValue(payload, SensorReading.class);

            // Adiciona timestamp se necessário
            if (reading.getTimestamp() == null) {
                reading.setTimestamp(Instant.now());
            }

            // Envia para Kafka
            producer.sendRawReading(reading);

            log.info("✓ Mensagem enviada para Kafka: sensor={}", reading.getSensorId());

        } catch (Exception e) {
            log.error("❌ ERRO ao processar mensagem MQTT do tópico {}: {}",
                    topic, e.getMessage(), e);
            // NÃO relança a exceção para não derrubar MQTT
        }
    }

    @Override
    public void deliveryComplete(IMqttDeliveryToken iMqttDeliveryToken) {
        log.info("Entrega de mensagem completa (token: {})", iMqttDeliveryToken.getMessageId());
    }
}