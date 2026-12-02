package com.bulanda.shop.order.infrastructure.redis;

import com.bulanda.shop.order.application.port.OrderRepository;
import com.bulanda.shop.order.domain.CustomerId;
import com.bulanda.shop.order.domain.Money;
import com.bulanda.shop.order.domain.Order;
import com.bulanda.shop.order.domain.OrderId;
import com.bulanda.shop.order.domain.OrderLine;
import com.bulanda.shop.order.domain.OrderStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Zamówienia w Redisie — klucze w osobnej przestrzeni niż koszyk ({@code order:*}).
 * <pre>
 * order:{orderId}        STRING      JSON zamówienia
 * user:{userId}:orders   SORTED SET  orderId, score = placedAt (ms)
 * </pre>
 * Zamówienie po złożeniu zmienia się rzadko i zawsze w całości, więc jeden JSON wystarcza
 * (inaczej niż koszyk, gdzie wiele urządzeń zmienia pojedyncze pozycje i potrzebne są atomowe różnice).
 * Do JSON-a trafia osobny rekord {@link OrderDocument}, a nie agregat — format zapisu nie wpływa na domenę.
 */
@Repository
@RequiredArgsConstructor
public class RedisOrderRepository implements OrderRepository {

    private static final RedisScript<Long> ADD_ORDER =
            RedisScript.of(new ClassPathResource("redis/order/add-order.lua"), Long.class);

    private final StringRedisTemplate redis;
    private final JsonMapper jsonMapper;

    @Override
    public boolean addIfAbsent(Order order) {
        Long added = redis.execute(ADD_ORDER,
                List.of(orderKey(order.id()), customerOrdersKey(order.customerId())),
                jsonMapper.writeValueAsString(OrderDocument.of(order)),
                String.valueOf(order.placedAt().toEpochMilli()),
                order.id().value().toString());
        return Long.valueOf(1).equals(added);
    }

    @Override
    public Optional<Order> findById(OrderId id) {
        return Optional.ofNullable(redis.opsForValue().get(orderKey(id))).map(this::read);
    }

    @Override
    public List<Order> findByCustomer(CustomerId customerId) {
        Set<String> ids = redis.opsForZSet().reverseRange(customerOrdersKey(customerId), 0, -1);
        if (ids == null || ids.isEmpty()) return List.of();
        List<String> keys = ids.stream().map(id -> orderKey(new OrderId(UUID.fromString(id)))).toList();
        List<String> values = redis.opsForValue().multiGet(keys);
        return values == null ? List.of() : values.stream().filter(Objects::nonNull).map(this::read).toList();
    }

    private Order read(String json) {
        return jsonMapper.readValue(json, OrderDocument.class).toDomain();
    }

    private static String orderKey(OrderId id) { return "order:" + id.value(); }
    private static String customerOrdersKey(CustomerId id) { return "user:" + id.value() + ":orders"; }

    /** Format zapisu zamówienia — oddzielony od agregatu. */
    record OrderDocument(UUID id, String customerId, UUID cartId, String status, List<LineDocument> lines,
                         Instant placedAt, Instant processingStartedAt) {

        record LineDocument(long productId, String name, BigDecimal unitPrice, int quantity) {
        }

        static OrderDocument of(Order o) {
            return new OrderDocument(o.id().value(), o.customerId().value(), o.sourceCartId(), o.status().name(),
                    o.lines().stream()
                            .map(l -> new LineDocument(l.productId(), l.name(), l.unitPrice().amount(), l.quantity()))
                            .toList(),
                    o.placedAt(), o.processingStartedAt());
        }

        Order toDomain() {
            return new Order(new OrderId(id), new CustomerId(customerId), cartId,
                    lines.stream()
                            .map(l -> new OrderLine(l.productId(), l.name(), new Money(l.unitPrice()), l.quantity()))
                            .toList(),
                    OrderStatus.valueOf(status), placedAt, processingStartedAt);
        }
    }
}
