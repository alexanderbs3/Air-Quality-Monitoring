package br.airquality.sensorregistry.repository;

import br.airquality.sensorregistry.model.Sensor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SensorRepository extends JpaRepository<Sensor, String> {


}
