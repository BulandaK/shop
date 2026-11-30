package com.bulanda.shop.cart.application.command;

import com.bulanda.shop.cart.application.pricing.PricedLine;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Zlecenie zamówienia generowane przy zatwierdzeniu koszyka. Ceny są zamrożone na chwilę zatwierdzenia. */
public record OrderRequest(UUID id, UUID cartId, String userId, List<PricedLine> lines,
                           BigDecimal total, Instant createdAt) {
}
