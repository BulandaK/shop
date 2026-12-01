package com.bulanda.shop.cart.application.command;

import com.bulanda.shop.cart.application.port.CartRepository;
import com.bulanda.shop.cart.domain.CartId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * Usuwa koszyki nieaktywne dłużej niż 15 minut i zwalnia zablokowane w nich produkty.
 * Komenda systemowa (bez użytkownika) — uruchamiana cyklicznie przez {@code CartExpiryScheduler}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExpireCartsHandler {

    static final int BATCH_SIZE = 100;

    private final CartRepository cartRepository;
    private final Clock clock;

    /** @return liczba usuniętych koszyków */
    public int handle() {
        Instant now = clock.instant();
        int deleted = 0;
        List<CartId> expired;
        do {
            expired = cartRepository.findExpired(now, BATCH_SIZE);
            for (CartId id : expired) {
                if (cartRepository.deleteExpired(id, now)) {
                    deleted++;
                    log.info("Koszyk {} wygasł — usunięto go i zwolniono blokady produktów", id.value());
                }
            }
        } while (expired.size() == BATCH_SIZE);
        return deleted;
    }
}
