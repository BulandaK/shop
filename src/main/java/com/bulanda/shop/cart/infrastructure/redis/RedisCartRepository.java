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
import com.bulanda.shop.cart.domain.exception.CartExpiredException;
import com.bulanda.shop.cart.domain.exception.CartNotFoundException;
import com.bulanda.shop.cart.domain.exception.CartNotOpenException;
import com.bulanda.shop.cart.domain.exception.EmptyCartException;
import com.bulanda.shop.cart.domain.exception.ProductLockedException;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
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
 * cart:{cartId}             HASH        userId, status, createdAt[, checkedOutAt]
 * cart:{cartId}:items       HASH        productId -> quantity
 * user:{userId}:cart        STRING      cartId ostatnio utworzonego koszyka
 * carts:expiry              SORTED SET  cartId, score = expiresAt (ms) — indeks wygasania
 * product:{productId}:locks HASH        cartId -> zablokowana ilość
 * </pre>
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
 *       produkt i zostałby on skasowany). Każdy skrypt sprawdza też status i wygaśnięcie koszyka, więc po
 *       zatwierdzeniu na jednym urządzeniu kolejne dodanie z innego dostaje błąd 409 zamiast "zniknąć".</li>
 *   <li><b>Zatwierdzenie zwraca zawartość z chwili zamknięcia.</b> Skrypt {@code checkout.lua} zmienia
 *       status i odczytuje pozycje atomowo, więc zlecenie zawiera dokładnie to, co było w koszyku
 *       w momencie zamknięcia — łącznie ze zmianami z innych urządzeń.</li>
 * </ol>
 * Agregat {@link Cart} wczytany w handlerze służy tylko do walidacji reguł biznesowych;
 * o ostatecznym stanie decyduje atomowa operacja w Redisie.
 *
 * <h2>Blokady produktów i wygasanie (15 minut)</h2>
 * <ul>
 *   <li>Dodanie produktu blokuje sztuki dla koszyka ({@code product:{id}:locks}). W tym samym skrypcie
 *       sprawdzane jest, czy suma blokad wszystkich koszyków nie przekroczy stanu magazynowego —
 *       dwa koszyki nie zarezerwują równolegle tej samej sztuki.</li>
 *   <li>Czas życia koszyka trzyma jeden sorted set {@code carts:expiry}. Każda zmiana koszyka ustawia
 *       score na "teraz + 15 min", co jednym {@code ZADD} przedłuża wszystkie jego blokady.</li>
 *   <li>Blokada wygasłego koszyka jest ignorowana przy liczeniu wolnych sztuk, więc przestaje działać
 *       dokładnie po 15 minutach. Fizyczne usunięcie koszyka i blokad robi
 *       {@code CartExpiryScheduler}: {@code ZRANGEBYSCORE carts:expiry -inf now} znajduje wygasłe koszyki.</li>
 * </ul>
 * Analiza "blokady w domenie koszyka czy produktów": {@code docs/blokady-produktow.md}.
 *
 * <h2>Skalowanie poziome</h2>
 * Aplikacja nie trzyma stanu koszyka w pamięci, więc dowolna liczba instancji może obsługiwać
 * żądania tego samego użytkownika — wspólnym źródłem prawdy jest Redis. Sprzątanie może działać
 * na wszystkich instancjach naraz: skrypt usuwający jest idempotentny.
 * Skrypty dotykają kluczy koszyka i produktu jednocześnie, więc zakładają jedną instancję główną Redisa
 * (ewentualnie z replikami / Sentinel), a nie Redis Cluster dzielący klucze między węzły.
 */
@Repository
public class RedisCartRepository implements CartRepository {

    private static final String OK = "OK";
    private static final String EXPIRY_KEY = "carts:expiry";

    private static final RedisScript<String> CREATE_CART = script("create-cart.lua", String.class);
    private static final RedisScript<String> CHANGE_QUANTITY = script("change-quantity.lua", String.class);
    private static final RedisScript<Long> RELEASE_EXPIRED = script("release-expired-cart.lua", Long.class);
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final RedisScript<List<String>> CHECKOUT = (RedisScript) script("checkout.lua", List.class);

    private final StringRedisTemplate redis;
    private final Clock clock;

    public RedisCartRepository(StringRedisTemplate redis, Clock clock) {
        this.redis = redis;
        this.clock = clock;
    }

    @Override
    public Optional<Cart> findById(CartId id) {
        Map<Object, Object> meta = redis.opsForHash().entries(metaKey(id));
        if (meta.isEmpty()) return Optional.empty();

        return Optional.of(new Cart(
                id,
                new UserId((String) meta.get("userId")),
                CartStatus.valueOf((String) meta.get("status")),
                Instant.parse((String) meta.get("createdAt")),
                expiresAt(id),
                items(id)));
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
                List.of(metaKey(id), userKey(event.userId()), EXPIRY_KEY),
                id.value().toString(), event.userId().value(),
                event.createdAt().toString(), millis(event.expiresAt()));
        ensureOk(result, id);
    }

    @Override
    public void addItem(ItemAdded event, long availableCount) {
        String result = changeQuantity(event.cartId(), event.productId(), event.quantity(),
                availableCount, event.newExpiresAt());
        if ("PRODUCT_LOCKED".equals(result)) throw new ProductLockedException(event.productId());
        ensureOk(result, event.cartId());
    }

    @Override
    public void removeItem(ItemRemoved event) {
        // Przy odejmowaniu stan magazynowy nie jest sprawdzany — przekazujemy 0.
        String result = changeQuantity(event.cartId(), event.productId(), -event.quantity(),
                0, event.newExpiresAt());
        ensureOk(result, event.cartId());
    }

    @Override
    public Map<ProductId, Integer> checkout(CartCheckedOut event) {
        CartId id = event.cartId();
        List<String> result = redis.execute(CHECKOUT,
                List.of(metaKey(id), itemsKey(id), userKey(event.userId()), EXPIRY_KEY),
                id.value().toString(), event.at().toString(), millis(clock.instant()),
                millis(event.reservedUntil()));
        ensureOk(result.getFirst(), id);

        Map<ProductId, Integer> items = new HashMap<>();
        for (int i = 1; i < result.size(); i += 2) {
            items.put(new ProductId(Long.valueOf(result.get(i))), Integer.valueOf(result.get(i + 1)));
        }
        return items;
    }

    @Override
    public List<CartId> findExpired(Instant now, int limit) {
        var ids = redis.opsForZSet().rangeByScore(EXPIRY_KEY, Double.NEGATIVE_INFINITY, now.toEpochMilli(), 0, limit);
        return ids == null ? List.of() : ids.stream().map(UUID::fromString).map(CartId::new).toList();
    }

    @Override
    public boolean deleteExpired(CartId id, Instant now) {
        Object userId = redis.opsForHash().get(metaKey(id), "userId");
        if (userId == null) {
            // Brak metadanych — został tylko osierocony wpis w indeksie.
            Long removed = redis.opsForZSet().remove(EXPIRY_KEY, id.value().toString());
            return removed != null && removed > 0;
        }

        List<String> keys = new ArrayList<>(List.of(EXPIRY_KEY, metaKey(id), itemsKey(id),
                userKey(new UserId((String) userId))));
        items(id).keySet().forEach(productId -> keys.add(locksKey(productId)));

        Long deleted = redis.execute(RELEASE_EXPIRED, keys, id.value().toString(), millis(now));
        return deleted != null && deleted == 1;
    }

    private String changeQuantity(CartId id, ProductId productId, int delta, long availableCount,
                                  Instant newExpiresAt) {
        return redis.execute(CHANGE_QUANTITY,
                List.of(metaKey(id), itemsKey(id), EXPIRY_KEY, locksKey(productId)),
                id.value().toString(), productId.value().toString(), Integer.toString(delta),
                Long.toString(availableCount), millis(clock.instant()), millis(newExpiresAt));
    }

    private Map<ProductId, Integer> items(CartId id) {
        Map<ProductId, Integer> items = new HashMap<>();
        redis.opsForHash().entries(itemsKey(id)).forEach((productId, quantity) ->
                items.put(new ProductId(Long.valueOf((String) productId)), Integer.valueOf((String) quantity)));
        return items;
    }

    /** Brak wpisu w indeksie traktujemy jak koszyk wygasły. */
    private Instant expiresAt(CartId id) {
        Double score = redis.opsForZSet().score(EXPIRY_KEY, id.value().toString());
        return score == null ? Instant.EPOCH : Instant.ofEpochMilli(score.longValue());
    }

    /** Tłumaczy kod zwrócony przez skrypt Lua na wyjątek domenowy. */
    private static void ensureOk(String result, CartId id) {
        switch (result) {
            case OK -> { }
            case "NOT_FOUND" -> throw new CartNotFoundException(id);
            case "NOT_OPEN" -> throw new CartNotOpenException(id);
            case "EXPIRED" -> throw new CartExpiredException(id);
            case "EMPTY" -> throw new EmptyCartException(id);
            default -> throw new IllegalStateException("Unexpected Redis script result: " + result);
        }
    }

    private static String millis(Instant instant) { return Long.toString(instant.toEpochMilli()); }

    private static String metaKey(CartId id) { return "cart:{" + id.value() + "}"; }
    private static String itemsKey(CartId id) { return "cart:{" + id.value() + "}:items"; }
    private static String userKey(UserId userId) { return "user:" + userId.value() + ":cart"; }
    private static String locksKey(ProductId id) { return "product:{" + id.value() + "}:locks"; }

    private static <T> RedisScript<T> script(String file, Class<T> resultType) {
        return RedisScript.of(new ClassPathResource("redis/cart/" + file), resultType);
    }
}
