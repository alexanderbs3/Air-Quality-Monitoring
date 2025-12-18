package br.airquality.service;

import br.airquality.common.AlertNotification;
import br.airquality.common.PollutionSpikeEvent;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class AlertService {

    private final SimpMessagingTemplate webSocket;
    private final ConcurrentHashMap<String, Long> rateLimit = new ConcurrentHashMap<>();

    private static final long RATE_LIMIT_WINDOW_MS = 5 * 60 * 1000; // 5 minutes

    public void processSpike(PollutionSpikeEvent spike) {
        String gridKey = gridKey(spike.getLatitude(), spike.getLongitude());


        Long now = System.currentTimeMillis();
        Long lastSent = rateLimit.get(gridKey);

        if (lastSent != null && (now - lastSent) < RATE_LIMIT_WINDOW_MS) {
            log.info("Alerta bloqueado por rate-limit na área {}", gridKey);
            return;
        }


        AlertNotification alert = AlertNotification.builder()
                .alertId(UUID.randomUUID().toString())
                .spikeId(spike.getSpikeId())
                .title("Alerta de Poluição do Ar" + spike.getSeverity())
                .message(String.format("PM2.5 atingiu %.1f µg/m³ (média %.1f)", spike.getPm25Value(), spike.getPm25Baseline()))
                .severity(spike.getSeverity())
                .latitude(spike.getLatitude())
                .latitude(spike.getLongitude())
                .triggeredAt(Instant.now())
                .affectedAreas(List.of(gridKey))
                .build();


        // 1. WebSocket para o mapa público
        webSocket.convertAndSend("/topic/alerts", alert);

        // 2. FCM Push (todos os usuários próximos receberão)
        sendFcmNotification(alert);

        // 3. Atualiza rate-limit
        rateLimit.put(gridKey, now);

        log.warn("ALERTA ENVIADO → {} em {}, {}", spike.getSeverity(), spike.getLatitude(), spike.getLongitude());
    }

    private void sendFcmNotification(AlertNotification alert) {
        Notification notification = Notification.builder()
                .setTitle(alert.getTitle())
                .setBody(alert.getMessage())
                .build();


        Message message = Message.builder()
                .setNotification(notification)
                .putData("latitude", String.valueOf(alert.getLatitude()))
                .putData("longitude", String.valueOf(alert.getLongitude()))
                .setTopic("air-quality-alerts") // todos os apps inscritos recebem
                .build();


        try {
            String response = FirebaseMessaging.getInstance().send(message);
            log.debug("FCM Notification sent: {}", response);
        } catch (Exception e) {
            log.error("Erro ao enviar FCM notification", e);
        }
    }

    private String gridKey(Double lat, Double lon) {
        if (lat == null || lon == null) return "unknown";
        int latGrid = (int) Math.floor(lat * 100);
        int lonGrid = (int) Math.floor(lon * 100);
        return latGrid + "_" + lonGrid;

    }


}
