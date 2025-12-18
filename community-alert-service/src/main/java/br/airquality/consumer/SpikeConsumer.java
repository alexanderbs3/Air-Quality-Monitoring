package br.airquality.consumer;

import br.airquality.common.kafka.KafkaTopics;
import br.airquality.common.PollutionSpikeEvent;
import br.airquality.service.AlertService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j

public class SpikeConsumer {

    private final AlertService alertService;

    @KafkaListener(
            topics = KafkaTopics.POLLUTION_SPIKES,
            groupId = "alert-service-v1",
            containerFactory = "kafkaListenerContainerFactory"
    )

    public void comsume(PollutionSpikeEvent spike){
        log.info("Spike recebido: sensor={} pm25={}", spike.getPrimarySensorId(), spike.getPm25Value());
        alertService.processSpike(spike);
    }


}
