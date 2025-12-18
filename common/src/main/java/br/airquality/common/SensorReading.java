package br.airquality.common;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SensorReading {

    private String sensorId;
    private Double pm25;
    private Double pm10;
    private Double temperature;
    private Double humidity;
    private Double latitude;
    private Double longitude;
    private Instant timestamp;
}