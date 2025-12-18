package br.airquality.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class PollutionSpikeEvent {

    private String spikeId;
    private String primarySensorId;
    private Double pm25Value;
    private Double pm25Baseline;
    private Double latitude;
    private Double longitude;
    private Instant detectedAt;
    private List<String> nearbySensorIds; // para futura source attribution
    private String severity; // LOW, MEDIUM, HIGH, EXTREME
}
