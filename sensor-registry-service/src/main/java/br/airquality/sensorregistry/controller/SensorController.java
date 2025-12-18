package br.airquality.sensorregistry.controller;

import br.airquality.sensorregistry.model.Sensor;
import br.airquality.sensorregistry.repository.SensorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID; // <--- NOVA IMPORTAÇÃO

@RestController
@RequestMapping("/api/v1/sensors")
@RequiredArgsConstructor
public class SensorController {

    private final SensorRepository repository;

    @PostMapping
    public Sensor register(@RequestBody Sensor sensor) {

        // 1. GERAÇÃO MANUAL DO ID (CORREÇÃO para ID nulo)
        if (sensor.getId() == null || sensor.getId().isEmpty()) {
            sensor.setId(UUID.randomUUID().toString());
        }

        // 2. Preenchimento de campos default
        sensor.setRegisteredAt(Instant.now());
        sensor.setActive(true);

        return repository.save(sensor);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Sensor> get(@PathVariable String id) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}