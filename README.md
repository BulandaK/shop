# Shop

Sklep w Spring Boot 4 / Java 25. Produkty są w PostgreSQL, a koszyk, zamówienia i powiadomienia w Redisie.

## Uruchomienie

```bash
docker compose up -d                     # postgres, redis, redisinsight (http://localhost:5540)
export JAVA_HOME=~/.jdks/ms-25.0.4.1
./mvnw spring-boot:run
```

Użytkownika identyfikuje nagłówek `X-User-Id` (bez logowania).

## Moduły

```
com.bulanda.shop
├── cart/        domena koszyka     (domain / application / infrastructure / api)
├── order/       domena zamówień    (domain / application / infrastructure / api)
├── contracts/   OrderRequested — jedyny wspólny typ obu domen
└── controller, service, ...         produkty i zakazane frazy (warstwowo)
```

Koszyk i zamówienia nie importują swoich klas. Komunikują się tylko przez kontrakt `contracts.OrderRequested`,
wysyłany jako zdarzenie aplikacyjne Springa. Pilnuje tego test `ModuleBoundariesTest` (ArchUnit).

## Przepływ danych: od koszyka do powiadomienia

```mermaid
sequenceDiagram
    actor U as Użytkownik
    participant C as Cart API
    participant R as Redis
    participant P as Product API
    participant O as Order (listener)

    U->>C: POST /carts
    C->>R: create-cart.lua (cart:{id}, user:{u}:cart, carts:expiry)
    C-->>U: 201 {cartId}

    U->>C: POST /carts/{id}/items {productId, quantity}
    C->>P: GET /products/{id} (cena, stan)
    C->>R: change-quantity.lua (HINCRBY + blokada product:{id}:locks, TTL 15 min)
    C-->>U: 204 albo 409 PRODUCT_LOCKED

    U->>C: POST /carts/{id}/checkout
    C->>R: checkout.lua (status CHECKED_OUT + zawartość z chwili zamknięcia, atomowo)
    C->>P: wycena pozycji
    C->>O: publishEvent(OrderRequested)
    O->>R: add-order.lua (SET order:{id} NX + ZADD user:{u}:orders)
    O->>R: LPUSH user:{u}:notifications "Rozpoczęliśmy realizację…"
    C-->>U: 201 {id, lines, total}

    U->>O: GET /orders/{id}    → status PROCESSING
    U->>O: GET /notifications  → ORDER_PROCESSING_STARTED
```

Ważne szczegóły:

- **Wiele urządzeń.** Każda zmiana koszyka to atomowa różnica (`+n`/`-n`) w skrypcie Lua, a nie zapis całego koszyka. Dlatego zmiany z telefonu i laptopa się sumują i żadna nie ginie.
- **Blokady.** Dodanie produktu blokuje sztuki na 15 minut, licząc od ostatniej zmiany koszyka. Po checkoucie blokada trwa jeszcze 15 minut, żeby zamówienie zdążyło przejąć rezerwację. Szczegóły: [docs/blokady-produktow.md](docs/blokady-produktow.md).
- **Idempotencja zamówień.** Id zamówienia to id zlecenia z koszyka. `SET NX` sprawia, że ponownie dostarczone zlecenie nie tworzy drugiego zamówienia ani drugiego powiadomienia.

### Klucze w Redisie

| Klucz | Typ | Zawartość |
|---|---|---|
| `cart:{cartId}` | HASH | userId, status, createdAt |
| `cart:{cartId}:items` | HASH | productId → ilość |
| `user:{userId}:cart` | STRING | ostatni koszyk użytkownika |
| `carts:expiry` | ZSET | cartId, score = expiresAt |
| `product:{productId}:locks` | HASH | cartId → zablokowana ilość |
| `order:{orderId}` | STRING | JSON zamówienia |
| `user:{userId}:orders` | ZSET | orderId, score = placedAt |
| `user:{userId}:notifications` | LIST | JSON powiadomień, najnowsze pierwsze (max 50) |

## API

| Metoda | Ścieżka | Opis |
|---|---|---|
| POST | `/api/v1/carts` | nowy koszyk → `{cartId}` |
| POST | `/api/v1/carts/{cartId}/items` | `{productId, quantity}` — dodaj / zablokuj |
| DELETE | `/api/v1/carts/{cartId}/items/{productId}?quantity=n` | usuń n sztuk |
| GET | `/api/v1/carts/{cartId}` | podgląd z cenami i sumą |
| POST | `/api/v1/carts/{cartId}/checkout` | zatwierdź → zlecenie |
| GET | `/api/v1/orders` | moje zamówienia (od najnowszych) |
| GET | `/api/v1/orders/{orderId}` | szczegóły zamówienia |
| GET | `/api/v1/notifications` | moje powiadomienia |

Błędy zwracane są jako `ProblemDetail` z polem `code`, np. `CART_NOT_OPEN` albo `ORDER_ACCESS_DENIED`.

## Testy w Bruno

Kolekcja jest w katalogu [`bruno/`](bruno). W Bruno wybierz *Open Collection* → `bruno/`, ustaw środowisko **local**
i uruchom całą kolekcję przez *Runner*. Foldery trzeba puszczać po kolei, bo każdy korzysta ze zmiennych
ustawionych wcześniej. Użytkownicy i nazwy produktów są losowane przy każdym przebiegu, więc kolekcję
można uruchamiać wiele razy na tej samej bazie.

Z wiersza poleceń:

```bash
cd bruno && npx @usebruno/cli run --env local -r
```

### Scenariusze

| Folder | Scenariusz | Oczekiwany wynik |
|---|---|---|
| **01 Przygotowanie** | Produkt A (3 szt., 25 zł) i B (10 szt., 10 zł); losowi `alice`, `bob`, `mallory` | 201 |
| **02 Zakup** | Alice: koszyk → 2× A → podgląd → checkout | suma 50.00, zlecenie 201 |
| | Lista i szczegóły zamówienia | 1 zamówienie, status `PROCESSING` |
| | Powiadomienia | dokładnie 1 × `ORDER_PROCESSING_STARTED` |
| **03 Zamknięty koszyk** | Dodanie do zatwierdzonego koszyka | 409 `CART_NOT_OPEN` |
| | Drugi checkout | 409, wciąż 1 zamówienie |
| **04 Blokady** | Bob bierze ostatnią sztukę A (2 trzyma zamówienie Alice) | 204 |
| | Bob chce jeszcze jedną | 409 `PRODUCT_LOCKED` |
| | Bob usuwa sztukę, checkout pustego koszyka | 204, potem 422 `CART_EMPTY` |
| **05 Wiele urządzeń** | Telefon +1 B, laptop +2 B na tym samym koszyku | koszyk ma 3 szt., suma 30.00 |
| | Laptop robi checkout, telefon próbuje dodać | 201, potem 409 `CART_NOT_OPEN` |
| | Powiadomienia Alice | 2, najnowsze pierwsze |
| **06 Izolacja i walidacja** | Mallory czyta koszyk i zamówienie Alice | 403 `CART_ACCESS_DENIED` / `ORDER_ACCESS_DENIED` |
| | Mallory pobiera swoje zamówienia i powiadomienia | puste listy |
| | Nieistniejące zamówienie / koszyk | 404 |
| | `quantity: 0`, brak `X-User-Id` | 400 |

Testy jednostkowe i architektury (nie wymagają Dockera):

```bash
./mvnw test -Dtest='OrderTest,PlaceOrderHandlerTest,ModuleBoundariesTest'
```
