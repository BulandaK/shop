package com.bulanda.shop.cart.infrastructure.redis;

import com.bulanda.shop.cart.application.port.CartRepository;
import com.bulanda.shop.cart.domain.Cart;
import com.bulanda.shop.cart.domain.CartId;
import com.bulanda.shop.cart.domain.CartStatus;
import com.bulanda.shop.cart.domain.ProductId;
import com.bulanda.shop.cart.domain.UserId;
import com.bulanda.shop.cart.domain.event.CartCheckedOut;
import com.bulanda.shop.cart.domain.event.CartCreated;
import com.bulanda.shop.cart.domain.event.ItemAdded;
import com.bulanda.shop.cart.domain.event.ItemRemoved;
import com.bulanda.shop.cart.domain.exception.CartNotFoundException;
import com.bulanda.shop.cart.domain.exception.CartNotOpenException;
import com.bulanda.shop.cart.domain.exception.EmptyCartException;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Koszyk przechowywany w Redisie.
 *
 * <h2>Układ kluczy</h2>
 * <pre>
 * cart:{cartId}        HASH    userId, status, createdAt, expiresAt[, checkedOutAt]
 * cart:{cartId}:items  HASH    productId -> quantity
 * user:{userId}:cart   STRING  cartId ostatnio utworzonego koszyka
 * </pre>
 * Nawiasy klamrowe to "hash tag" Redisa: oba klucze koszyka trafiają do tego samego slotu,
 * więc skrypty Lua działają na nich także w Redis Cluster.
 *
 * <h2>Spójność operacji z wielu urządzeń</h2>
 * Problem: ten sam użytkownik zmienia koszyk równocześnie z telefonu i laptopa. Gdyby aplikacja
 * wczytywała cały koszyk, zmieniała go w pamięci i zapisywała z powrotem (read-modify-write),
 * zapis jednego urządzenia nadpisałby zmianę drugiego — operacja by zginęła ("lost update").
 * <p>
 * Rozwiązanie:
 * <ol>
 *   <li><b>Nigdy nie zapisujemy całego koszyka.</b> Każda komenda zapisuje tylko swoją różnicę
 *       (zdarzenie domenowe), np. "+2 sztuki produktu 7", a nie "w koszyku są 3 sztuki".</li>
 *   <li><b>Różnica jest nakładana atomowo po stronie Redisa.</b> Redis wykonuje komendy i skrypty Lua
 *       jednowątkowo, jedną po drugiej. {@code HINCRBY} wykonany równocześnie przez dwa urządzenia
 *       daje sumę obu zmian — żadna nie ginie (dwa razy +1 = +2).</li>
 *   <li><b>Sprawdzenie + zmiana w jednym skrypcie Lua.</b> Usunięcie to {@code HINCRBY -n} i ewentualne
 *       {@code HDEL} przy ilości ≤ 0 — osobno byłyby wyścigiem (między nimi inne urządzenie mogłoby dodać
 *       produkt i zostałby on skasowany). Każdy skrypt sprawdza też status koszyka, więc po zatwierdzeniu
 *       na jednym urządzeniu kolejne dodanie z innego dostaje błąd 409 zamiast "zniknąć".</li>
 *   <li><b>Zatwierdzenie zwraca zawartość z chwili zamknięcia.</b> Skrypt {@code checkout.lua} zmienia
 *       status i odczytuje pozycje atomowo, więc zlecenie zawiera dokładnie to, co było w koszyku
 *       w momencie zamknięcia — łącznie ze zmianami z innych urządzeń.</li>
 * </ol>
 * Agregat {@link Cart} wczytany w handlerze służy tylko do walidacji reguł biznesowych;
 * o ostatecznym stanie decyduje atomowa operacja w Redisie.
 *
 * <h2>Skalowanie poziome</h2>
 * Aplikacja nie trzyma stanu koszyka w pamięci, więc dowolna liczba instancji może obsługiwać
 * żądania tego samego użytkownika — wspólnym źródłem prawdy jest Redis.
 */
@Repository
public class RedisCartRepository implements CartRepository {

    private static final String OK = "OK";

    private static final RedisScript<String> CREATE_CART = script("create-cart.lua", String.class);
    private static final RedisScript<String> CHANGE_QUANTITY = script("change-quantity.lua", String.class);
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final RedisScript<List<String>> CHECKOUT = (RedisScript) script("checkout.lua", List.class);

    private final StringRedisTemplate redis;

    public RedisCartRepository(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public Optional<Cart> findById(CartId id) {
        Map<Object, Object> meta = redis.opsForHash().entries(metaKey(id));
        if (meta.isEmpty()) return Optional.empty();

        Map<ProductId, Integer> items = new HashMap<>();
        redis.opsForHash().entries(itemsKey(id)).forEach((productId, quantity) ->
                items.put(new ProductId(Long.valueOf((String) productId)), Integer.valueOf((String) quantity)));

        return Optional.of(new Cart(
                id,
                new UserId((String) meta.get("userId")),
                CartStatus.valueOf((String) meta.get("status")),
                Instant.parse((String) meta.get("createdAt")),
                Instant.parse((String) meta.get("expiresAt")),
                items));
    }

    @Override
    public Optional<CartId> findOpenCartOf(UserId userId) {
        return Optional.ofNullable(redis.opsForValue().get(userKey(userId)))
                .map(UUID::fromString)
                .map(CartId::new);
    }

    @Override
    public void create(CartCreated event) {
        CartId id = event.cartId();
        String result = redis.execute(CREATE_CART,
                List.of(metaKey(id), userKey(event.userId())),
                id.value().toString(), event.userId().value(),
                event.createdAt().toString(), event.expiresAt().toString());
        ensureOk(result, id);
    }

    @Override
    public void addItem(ItemAdded event) {
        changeQuantity(event.cartId(), event.productId(), event.quantity(), event.newExpiresAt());
    }

    @Override
    public void removeItem(ItemRemoved event) {
        changeQuantity(event.cartId(), event.productId(), -event.quantity(), event.newExpiresAt());
    }

    @Override
    public Map<ProductId, Integer> checkout(CartCheckedOut event) {
        CartId id = event.cartId();
        List<String> result = redis.execute(CHECKOUT,
                List.of(metaKey(id), itemsKey(id), userKey(event.userId())),
                id.value().toString(), event.at().toString());
        ensureOk(result.getFirst(), id);

        Map<ProductId, Integer> items = new HashMap<>();
        for (int i = 1; i < result.size(); i += 2) {
            items.put(new ProductId(Long.valueOf(result.get(i))), Integer.valueOf(result.get(i + 1)));
        }
        return items;
    }

    private void changeQuantity(CartId id, ProductId productId, int delta, Instant newExpiresAt) {
        String result = redis.execute(CHANGE_QUANTITY,
                List.of(metaKey(id), itemsKey(id)),
                productId.value().toString(), Integer.toString(delta), newExpiresAt.toString());
        ensureOk(result, id);
    }

    /** Tłumaczy kod zwrócony przez skrypt Lua na wyjątek domenowy. */
    private static void ensureOk(String result, CartId id) {
        switch (result) {
            case OK -> { }
            case "NOT_FOUND" -> throw new CartNotFoundException(id);
            case "NOT_OPEN" -> throw new CartNotOpenException(id);
            case "EMPTY" -> throw new EmptyCartException(id);
            default -> throw new IllegalStateException("Unexpected Redis script result: " + result);
        }
    }

    private static String metaKey(CartId id) { return "cart:{" + id.value() + "}"; }
    private static String itemsKey(CartId id) { return "cart:{" + id.value() + "}:items"; }
    private static String userKey(UserId userId) { return "user:" + userId.value() + ":cart"; }

    private static <T> RedisScript<T> script(String file, Class<T> resultType) {
        return RedisScript.of(new ClassPathResource("redis/cart/" + file), resultType);
    }
}
