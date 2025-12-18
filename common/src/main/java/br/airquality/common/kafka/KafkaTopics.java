package br.airquality.common.kafka;

public final class KafkaTopics {
    public static final String RAW_READINGS = "raw-readings";
    public static final String POLLUTION_SPIKES = "pollution-spikes";

    // Apenas um construtor privado – evita instanciação
    private KafkaTopics() {
        throw new UnsupportedOperationException("Utility class");
    }
}
