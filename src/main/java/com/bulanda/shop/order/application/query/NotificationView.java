package com.bulanda.shop.order.application.query;

import java.time.Instant;
import java.util.UUID;

public record NotificationView(UUID id, UUID orderId, String type, String message, Instant createdAt) {
}
