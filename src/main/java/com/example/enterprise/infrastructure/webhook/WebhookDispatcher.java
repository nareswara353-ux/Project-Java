package com.example.enterprise.infrastructure.webhook;

import com.example.enterprise.domain.event.ProductEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class WebhookDispatcher {

    private final JpaWebhookRepository webhookRepository;
    private final RestTemplate webhookRestTemplate;
    private final ObjectMapper objectMapper;

    public void dispatch(ProductEvent event) {
        List<WebhookEntity> targets = webhookRepository.findByActiveTrue();
        if (targets.isEmpty()) {
            return;
        }

        String eventType = event.getClass().getSimpleName();
        String payload;
        try {
            payload = objectMapper.writeValueAsString(event);
        } catch (Exception e) {
            log.error("Failed to serialize event for webhook dispatch", e);
            return;
        }

        for (WebhookEntity webhook : targets) {
            if (!webhook.subscribesTo(eventType)) {
                continue;
            }
            deliver(webhook, payload, eventType);
        }
    }

    private void deliver(WebhookEntity webhook, String payload, String eventType) {
        String signature = HmacSigner.sign(payload, webhook.getSecret());
        String deliveryId = UUID.randomUUID().toString();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Webhook-Signature", signature);
        headers.set("X-Webhook-Delivery", deliveryId);
        headers.set("X-Webhook-Event", eventType);
        headers.set("User-Agent", "java-enterprise-portfolio/1.0");

        try {
            var response = webhookRestTemplate.postForEntity(
                    webhook.getUrl(),
                    new HttpEntity<>(payload, headers),
                    String.class);
            log.info("Webhook {} delivered event {} (deliveryId={}, status={})",
                    webhook.getId(), eventType, deliveryId, response.getStatusCode());
        } catch (Exception e) {
            log.warn("Webhook {} failed to deliver event {} (deliveryId={}): {}",
                    webhook.getId(), eventType, deliveryId, e.getMessage());
        }
    }
}
