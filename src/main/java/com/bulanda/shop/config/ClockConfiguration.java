package com.bulanda.shop.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Wspólny zegar dla wszystkich modułów. Celowo poza koszykiem i zamówieniami — gdyby był w jednym
 * z nich, drugi moduł nie uruchomiłby się bez niego.
 */
@Configuration
public class ClockConfiguration {

    /** Zegar jako zależność — w testach use case'ów można podstawić {@code Clock.fixed(...)}. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
