package br.airquality.analytics.stream;


import br.airquality.common.kafka.KafkaTopics;
import br.airquality.common.PollutionSpikeEvent;
import br.airquality.common.SensorReading;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.KStream;
import org.apache.kafka.streams.kstream.Produced;
import org.apache.kafka.streams.kstream.Transformer;
import org.apache.kafka.streams.processor.ProcessorContext;
import org.apache.kafka.streams.processor.PunctuationType;
import org.apache.kafka.streams.state.KeyValueStore;
import org.apache.kafka.streams.state.StoreBuilder;
import org.apache.kafka.streams.state.Stores;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.support.serializer.JsonSerde;

import java.time.Duration;
import java.time.Instant;
import java.util.Properties;
import java.util.UUID;

@Configuration
@EnableKafkaStreams
@Slf4j
public class PollutionSpikeTopology {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    private static final String MOVING_AVG_STORE = "pm25-1h-avg-store";

    @Bean
    public KafkaStreams kafkaStreams(StreamsBuilder builder) {

        // ==== Serdes ====
        Serde<String> stringSerde = Serdes.String();
        Serde<SensorReading> readingSerde = new JsonSerde<>(SensorReading.class);
        Serde<PollutionSpikeEvent> spikeSerde = new JsonSerde<>(PollutionSpikeEvent.class);

        // ==== State store para média móvel de 1h (persistente com RocksDB) ====
        StoreBuilder<KeyValueStore<String, Double>> avgStoreBuilder =
                Stores.keyValueStoreBuilder(
                        Stores.persistentKeyValueStore(MOVING_AVG_STORE),
                        stringSerde,
                        Serdes.Double()
                );
        builder.addStateStore(avgStoreBuilder);

        // ==== Stream de leituras brutas ====
        KStream<String, SensorReading> rawStream = builder.stream(
                KafkaTopics.RAW_READINGS,
                Consumed.with(stringSerde, readingSerde)
        );

        // Filtra e extrai apenas PM2.5 válido
        KStream<String, Double> pm25Stream = rawStream
                .filter((key, reading) -> reading != null && reading.getPm25() != null && reading.getPm25() > 0)
                .mapValues(SensorReading::getPm25);

        // ==== Transform com acesso ao state store (detecção real de pico) ====
        pm25Stream.transform(() -> new SpikeDetectionTransformer(), MOVING_AVG_STORE)
                .filter((key, event) -> event != null)
                .to(KafkaTopics.POLLUTION_SPIKES,
                        Produced.with(stringSerde, spikeSerde));

        // ==== Configuração do Kafka Streams (exactly-once v2 + RocksDB) ====
        Properties props = new Properties();
        props.put(StreamsConfig.APPLICATION_ID_CONFIG, "pollution-analytics-v1");
        props.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(StreamsConfig.PROCESSING_GUARANTEE_CONFIG, StreamsConfig.EXACTLY_ONCE_V2);
        props.put(StreamsConfig.DEFAULT_KEY_SERDE_CLASS_CONFIG, Serdes.String().getClass());
        props.put(StreamsConfig.DEFAULT_VALUE_SERDE_CLASS_CONFIG, Serdes.String().getClass());
        props.put(StreamsConfig.STATE_DIR_CONFIG, "/tmp/kafka-streams");

        KafkaStreams streams = new KafkaStreams(builder.build(), props);
        streams.start();

        Runtime.getRuntime().addShutdownHook(new Thread(streams::close));
        return streams;
    }

    /**
     * Transformer que:
     * 1. Atualiza média móvel de 1h no state store
     * 2. Compara valor atual com baseline real
     * 3. Emite PollutionSpikeEvent se for pico
     */
    private static class SpikeDetectionTransformer implements Transformer<String, Double, KeyValue<String, PollutionSpikeEvent>> {

        private KeyValueStore<String, Double> avgStore;
        private ProcessorContext context;

        private static final double FALLBACK_BASELINE = 25.0;
        private static final double ABSOLUTE_THRESHOLD = 100.0;

        @Override
        @SuppressWarnings("unchecked")
        public void init(ProcessorContext context) {
            this.context = context;
            this.avgStore = (KeyValueStore<String, Double>) context.getStateStore(MOVING_AVG_STORE);

            // Atualiza média a cada 30 segundos (punctuator)
            context.schedule(Duration.ofSeconds(30), PunctuationType.WALL_CLOCK_TIME, timestamp -> {
                // Não precisa fazer nada aqui – a média já é recalculada a cada mensagem
            });
        }

        @Override
        public KeyValue<String, PollutionSpikeEvent> transform(String sensorId, Double currentPm25) {

            // 1. Atualiza média móvel simples (exponencial poderia ser melhor, mas simples já resolve)
            Double currentAvg = avgStore.get(sensorId);
            if (currentAvg == null) {
                currentAvg = FALLBACK_BASELINE;
            }
            double newAvg = (currentAvg * 0.95) + (currentPm25 * 0.05); // decaimento suave
            avgStore.put(sensorId, newAvg);

            // 2. Detecção de pico
            boolean isSpike = currentPm25 > ABSOLUTE_THRESHOLD || currentPm25 > (newAvg * 3.0);

            if (isSpike) {
                PollutionSpikeEvent event = PollutionSpikeEvent.builder()
                        .spikeId(UUID.randomUUID().toString())
                        .primarySensorId(sensorId)
                        .pm25Value(currentPm25)
                        .pm25Baseline(Math.round(newAvg * 10) / 10.0)
                        .detectedAt(Instant.now())
                        .nearbySensorIds(java.util.List.of())
                        .severity(determineSeverity(currentPm25))
                        .build();

                log.warn("SPIKE DETECTADO! Sensor={} PM2.5={} (baseline={})", sensorId, currentPm25, newAvg);

                return KeyValue.pair(sensorId, event);
            }

            return null; // sem pico → não emite nada
        }

        private String determineSeverity(double pm25) {
            if (pm25 > 250) return "EXTREME";
            if (pm25 > 150) return "HIGH";
            if (pm25 > 100) return "MEDIUM";
            return "LOW";
        }

        @Override
        public void close() {}
    }
}