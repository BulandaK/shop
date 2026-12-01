package com.bulanda.shop.cart.infrastructure.scheduling;

import com.bulanda.shop.cart.application.command.ExpireCartsHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cyklicznie uruchamia sprzątanie wygasłych koszyków. Może działać na każdej instancji aplikacji
 * jednocześnie — usuwanie w Redisie jest atomowe i idempotentne, więc koszyk zostanie usunięty raz.
 */
@Component
@RequiredArgsConstructor
public class CartExpiryScheduler {

    private final ExpireCartsHandler expireCartsHandler;

    @Scheduled(fixedDelayString = "${cart.expiry-sweep.interval-ms:30000}")
    void sweep() {
        expireCartsHandler.handle();
    }
}
