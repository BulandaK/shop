package com.bulanda.shop.cart.infrastructure.http;

import com.bulanda.shop.cart.application.port.ProductCatalog;
import com.bulanda.shop.cart.application.port.ProductInfo;
import com.bulanda.shop.cart.domain.Money;
import com.bulanda.shop.cart.domain.ProductId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Adapter serwisu produktów po HTTP. Koszyk nie zna encji {@code Product} ani jej repozytorium —
 * zna tylko kontrakt REST, więc serwis produktów można wydzielić do osobnej aplikacji,
 * zmieniając jedynie {@code cart.product-service.base-url}.
 */
@Component
public class HttpProductCatalog implements ProductCatalog {

    private final RestClient restClient;

    public HttpProductCatalog(@Value("${cart.product-service.base-url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    @Override
    public Optional<ProductInfo> find(ProductId id) {
        try {
            ProductResponse product = restClient.get()
                    .uri("/api/v1/products/{id}", id.value())
                    .retrieve()
                    .body(ProductResponse.class);
            return Optional.ofNullable(product)
                    .map(p -> new ProductInfo(id, p.name(), new Money(p.price()),
                            p.availableCount() == null ? 0 : p.availableCount()));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }

    record ProductResponse(Long id, String name, BigDecimal price, Long availableCount) {
    }
}
