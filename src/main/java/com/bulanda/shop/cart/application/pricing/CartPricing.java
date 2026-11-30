package com.bulanda.shop.cart.application.pricing;

import com.bulanda.shop.cart.application.port.ProductCatalog;
import com.bulanda.shop.cart.domain.Money;
import com.bulanda.shop.cart.domain.ProductId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Wycenia zawartość koszyka cenami z serwisu produktów.
 * Wspólne dla podglądu koszyka (query) i zlecenia przy zatwierdzeniu (command) — DRY.
 */
@Component
@RequiredArgsConstructor
public class CartPricing {

    private final ProductCatalog productCatalog;

    public PricedCart price(Map<ProductId, Integer> items) {
        List<PricedLine> lines = items.entrySet().stream()
                .sorted(Comparator.comparing(e -> e.getKey().value()))
                .map(e -> line(e.getKey(), e.getValue()))
                .toList();

        Money total = lines.stream()
                .filter(PricedLine::available)
                .map(line -> new Money(line.lineTotal()))
                .reduce(Money.ZERO, Money::add);

        return new PricedCart(lines, total.amount());
    }

    private PricedLine line(ProductId productId, int quantity) {
        return productCatalog.find(productId)
                .map(p -> PricedLine.available(productId.value(), p.name(), p.price().amount(),
                        quantity, p.price().times(quantity).amount()))
                .orElseGet(() -> PricedLine.unavailable(productId.value(), quantity));
    }
}
