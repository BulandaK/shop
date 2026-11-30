-- Zmienia ilość produktu w koszyku: delta > 0 dodaje, delta < 0 odejmuje.
-- Sprawdzenie statusu i zmiana ilości wykonują się atomowo (Redis nie przeplata skryptów),
-- więc nie da się dodać produktu do koszyka, który inne urządzenie właśnie zatwierdziło.
-- KEYS[1] = cart:{cartId}          (hash z metadanymi)
-- KEYS[2] = cart:{cartId}:items    (hash productId -> quantity)
-- ARGV[1] = productId, ARGV[2] = delta, ARGV[3] = nowy expiresAt (przesuwane wygaśnięcie)
local status = redis.call('HGET', KEYS[1], 'status')
if not status then return 'NOT_FOUND' end
if status ~= 'OPEN' then return 'NOT_OPEN' end

local quantity = redis.call('HINCRBY', KEYS[2], ARGV[1], ARGV[2])
if quantity <= 0 then
    redis.call('HDEL', KEYS[2], ARGV[1])
end
redis.call('HSET', KEYS[1], 'expiresAt', ARGV[3])
return 'OK'
