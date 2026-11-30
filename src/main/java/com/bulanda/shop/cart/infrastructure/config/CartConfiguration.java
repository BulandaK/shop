package com.bulanda.shop.cart.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class CartConfiguration {

    /** Zegar jako zależność — w testach use case'ów można podstawić {@code Clock.fixed(...)}. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
