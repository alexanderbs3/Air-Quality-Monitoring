//package br.airquality.kafka;
//
//import br.airquality.common.SensorReading;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import lombok.RequiredArgsConstructor;
//import lombok.SneakyThrows;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.kafka.core.KafkaTemplate;
//import org.springframework.stereotype.Component;
//
//@Component
//@RequiredArgsConstructor
//@Slf4j
//
//public class RawReadingProducer {
//
//    private final KafkaTemplate<String, String> kafkaTemplate;
//    private final ObjectMapper objectMapper = new ObjectMapper();
//
//    private static final String TOPIC = "raw-readings";
//
//    @SneakyThrows
//    public void sendRawReading(SensorReading reading) {
//        String message = objectMapper.writeValueAsString(reading);
//
//        kafkaTemplate.send(TOPIC, reading.getSensorId(), message)
//                .whenComplete((result, ex) -> {
//                    if (ex == null) {
//                        log.debug("Mensagem enviada para Kafka: sensor={}, offset={}",
//                                reading.getSensorId(), result.getRecordMetadata().offset());
//                    } else {
//                        log.error("Erro ao enviar mensagem para Kafka: sensor={}",
//                                reading.getSensorId(), ex);
//                    }
//                });
//    }
//
//
//}
