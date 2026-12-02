package com.bulanda.shop.order.infrastructure.notification;

import com.bulanda.shop.order.application.port.NotificationInbox;
import com.bulanda.shop.order.application.port.OrderNotifier;
import com.bulanda.shop.order.application.query.NotificationView;
import com.bulanda.shop.order.domain.CustomerId;
import com.bulanda.shop.order.domain.event.OrderProcessingStarted;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.UUID;

/**
 * Powiadomienia w aplikacji ("dzwoneczek"): każdy klient ma skrzynkę w Redisie, z której frontend
 * pobiera powiadomienia przez {@code GET /api/v1/notifications}. Dodatkowo powiadomienie trafia do logu.
 * <pre>
 * user:{userId}:notifications   LIST   JSON powiadomień, najnowsze na początku (max {@value #MAX_KEPT})
 * </pre>
 * Inny kanał (e-mail, SMS, push, RabbitMQ) to po prostu kolejna implementacja {@link OrderNotifier}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisNotificationInbox implements OrderNotifier, NotificationInbox {

    static final int MAX_KEPT = 50;
    static final String PROCESSING_STARTED = "ORDER_PROCESSING_STARTED";

    private final StringRedisTemplate redis;
    private final JsonMapper jsonMapper;

    @Override
    public void processingStarted(OrderProcessingStarted event) {
        String message = "Rozpoczęliśmy realizację Twojego zamówienia %s na kwotę %s zł."
                .formatted(event.orderId().value(), event.total().amount());
        NotificationView notification = new NotificationView(UUID.randomUUID(), event.orderId().value(),
                PROCESSING_STARTED, message, event.at());

        String key = key(event.customerId());
        redis.opsForList().leftPush(key, jsonMapper.writeValueAsString(notification));
        redis.opsForList().trim(key, 0, MAX_KEPT - 1);
        log.info("Powiadomienie dla {}: {}", event.customerId().value(), message);
    }

    @Override
    public List<NotificationView> latest(CustomerId customerId, int limit) {
        List<String> raw = redis.opsForList().range(key(customerId), 0, limit - 1);
        if (raw == null) return List.of();
        return raw.stream().map(json -> jsonMapper.readValue(json, NotificationView.class)).toList();
    }

    private static String key(CustomerId customerId) {
        return "user:" + customerId.value() + ":notifications";
    }
}
