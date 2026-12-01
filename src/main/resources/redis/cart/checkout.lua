-- Zamyka koszyk i zwraca jego zawartość z chwili zamknięcia (atomowo).
-- Pierwszy element wyniku to status ('OK', 'NOT_FOUND', 'NOT_OPEN', 'EXPIRED', 'EMPTY'),
-- przy 'OK' dalej są pary productId, quantity.
-- Blokady produktów zostają na kolejne 15 minut — w tym czasie proces realizacji zamówienia
-- przejmuje rezerwację; potem koszyk wraz z blokadami usuwa sprzątanie (release-expired-cart.lua).
-- KEYS[1] = cart:{cartId}, KEYS[2] = cart:{cartId}:items, KEYS[3] = user:{userId}:cart,
-- KEYS[4] = carts:expiry
-- ARGV[1] = cartId, ARGV[2] = checkedOutAt, ARGV[3] = now (ms), ARGV[4] = reservedUntil (ms)
local status = redis.call('HGET', KEYS[1], 'status')
if not status then return {'NOT_FOUND'} end
if status ~= 'OPEN' then return {'NOT_OPEN'} end
local expiresAt = tonumber(redis.call('ZSCORE', KEYS[4], ARGV[1]))
if not expiresAt or expiresAt <= tonumber(ARGV[3]) then return {'EXPIRED'} end
if redis.call('HLEN', KEYS[2]) == 0 then return {'EMPTY'} end

redis.call('HSET', KEYS[1], 'status', 'CHECKED_OUT', 'checkedOutAt', ARGV[2])
if redis.call('GET', KEYS[3]) == ARGV[1] then
    redis.call('DEL', KEYS[3])
end
redis.call('ZADD', KEYS[4], ARGV[4], ARGV[1])

local result = redis.call('HGETALL', KEYS[2])
table.insert(result, 1, 'OK')
return result
