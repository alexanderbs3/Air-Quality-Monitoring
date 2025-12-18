package br.airquality.common.kafka;

import br.airquality.common.SensorReading;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@RequiredArgsConstructor
@Component
public class RawReadingProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    private static final String TOPIC = "raw-readings";

    public void sendRawReading(SensorReading reading) {
        try {
            String message = objectMapper.writeValueAsString(reading);
            kafkaTemplate.send(TOPIC, reading.getSensorId(), message)
                    .whenComplete((result, ex) -> {
                        if (ex == null) {
                            log.debug("✓ Mensagem enviada para Kafka: sensor={}, offset={}",
                                    reading.getSensorId(), result.getRecordMetadata().offset());
                        } else {
                            log.error("❌ Erro ao enviar para Kafka: sensor={}", reading.getSensorId(), ex);
                        }
                    });
        } catch (Exception e) {
            log.error("❌ Erro ao serializar mensagem: sensor={}", reading.getSensorId(), e);
        }
    }
}