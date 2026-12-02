package com.bulanda.shop.contracts;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Kontrakt integracyjny ("published language") między domeną koszyka a domeną zamówień.
 * <p>
 * Koszyk publikuje to zdarzenie po zatwierdzeniu, zamówienia je odbierają. Żadna z domen
 * nie importuje klas drugiej — obie zależą tylko od tego pakietu, który zawiera wyłącznie
 * proste typy danych (bez logiki i bez Springa). Dzięki temu każdą domenę można rozwijać,
 * testować, a w przyszłości wydzielić do osobnego serwisu (wtedy ten rekord staje się
 * wiadomością w kolejce, np. RabbitMQ) bez zmian w drugiej.
 *
 * @param requestId identyfikator zlecenia — stały dla danego zatwierdzenia, służy do idempotencji
 */
public record OrderRequested(UUID requestId, UUID cartId, String userId, List<Line> lines,
                             BigDecimal total, Instant requestedAt) {

    public OrderRequested {
        lines = List.copyOf(lines);
    }

    public record Line(Long productId, String name, BigDecimal unitPrice, int quantity) {
    }
}
