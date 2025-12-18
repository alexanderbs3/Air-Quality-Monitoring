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


public class AlertNotification {

    private String alertId;
    private String spikeId;
    private String title;
    private String message;
    private String severity;
    private Double latitude;
    private Double longitude;
    private Instant triggeredAt;
    private List<String> affectedAreas;
}
