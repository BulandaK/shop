-- Zmienia ilość produktu w koszyku (delta > 0 dodaje, delta < 0 odejmuje) i jednocześnie
-- aktualizuje blokadę tego produktu. Wszystko wykonuje się atomowo (Redis nie przeplata skryptów),
-- więc dwa koszyki nie zablokują tej samej sztuki, a zatwierdzony/wygasły koszyk nie przyjmie zmian.
--
-- KEYS[1] = cart:{cartId}                   (hash z metadanymi)
-- KEYS[2] = cart:{cartId}:items             (hash productId -> quantity)
-- KEYS[3] = carts:expiry                    (sorted set cartId -> expiresAt w ms)
-- KEYS[4] = product:{productId}:locks       (hash cartId -> zablokowana ilość)
-- ARGV[1] = cartId, ARGV[2] = productId, ARGV[3] = delta,
-- ARGV[4] = availableCount (stan magazynowy, sprawdzany tylko przy dodawaniu),
-- ARGV[5] = now (ms), ARGV[6] = nowy expiresAt (ms) — 15 min od ostatniej zmiany
local status = redis.call('HGET', KEYS[1], 'status')
if not status then return 'NOT_FOUND' end
if status ~= 'OPEN' then return 'NOT_OPEN' end

local now = tonumber(ARGV[5])
local expiresAt = tonumber(redis.call('ZSCORE', KEYS[3], ARGV[1]))
if not expiresAt or expiresAt <= now then return 'EXPIRED' end

local delta = tonumber(ARGV[3])
if delta > 0 then
    -- Blokady innych koszyków liczą się tylko, dopóki te koszyki nie wygasły.
    -- Dzięki temu blokada przestaje działać dokładnie po 15 minutach,
    -- nawet jeśli sprzątanie (CartExpiryScheduler) jeszcze nie usunęło koszyka.
    local lockedByOthers = 0
    local locks = redis.call('HGETALL', KEYS[4])
    for i = 1, #locks, 2 do
        if locks[i] ~= ARGV[1] then
            local otherExpiresAt = tonumber(redis.call('ZSCORE', KEYS[3], locks[i]))
            if otherExpiresAt and otherExpiresAt > now then
                lockedByOthers = lockedByOthers + tonumber(locks[i + 1])
            end
        end
    end
    local mine = tonumber(redis.call('HGET', KEYS[2], ARGV[2]) or '0')
    if lockedByOthers + mine + delta > tonumber(ARGV[4]) then return 'PRODUCT_LOCKED' end
end

local quantity = redis.call('HINCRBY', KEYS[2], ARGV[2], delta)
if quantity <= 0 then
    redis.call('HDEL', KEYS[2], ARGV[2])
    redis.call('HDEL', KEYS[4], ARGV[1])
else
    redis.call('HSET', KEYS[4], ARGV[1], quantity)
end
-- Przesunięcie wygaśnięcia koszyka przedłuża jednocześnie wszystkie jego blokady.
redis.call('ZADD', KEYS[3], ARGV[6], ARGV[1])
return 'OK'
