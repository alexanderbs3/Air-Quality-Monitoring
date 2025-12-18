package br.airquality.sensorregistry.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "sensors")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Sensor {

    @Id
    @Column(name = "id", length = 36, nullable = false) // Garante que o ID String seja VARCHAR(36)
    private String id;

    @Column(name = "owner_id") // Mapeamento explícito
    private String ownerId;

    private Double latitude;
    private Double longitude;

    @Column(name = "registered_at", nullable = false) // Garante mapeamento correto para TIMESTAMP
    private Instant registeredAt;

    private boolean active = true;
}