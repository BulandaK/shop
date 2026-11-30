-- Zamyka koszyk i zwraca jego zawartość z chwili zamknięcia (atomowo).
-- Pierwszy element wyniku to status ('OK', 'NOT_FOUND', 'NOT_OPEN', 'EMPTY'),
-- przy 'OK' dalej są pary productId, quantity.
-- KEYS[1] = cart:{cartId}, KEYS[2] = cart:{cartId}:items, KEYS[3] = user:{userId}:cart
-- ARGV[1] = cartId, ARGV[2] = checkedOutAt
local status = redis.call('HGET', KEYS[1], 'status')
if not status then return {'NOT_FOUND'} end
if status ~= 'OPEN' then return {'NOT_OPEN'} end
if redis.call('HLEN', KEYS[2]) == 0 then return {'EMPTY'} end

redis.call('HSET', KEYS[1], 'status', 'CHECKED_OUT', 'checkedOutAt', ARGV[2])
if redis.call('GET', KEYS[3]) == ARGV[1] then
    redis.call('DEL', KEYS[3])
end

local result = redis.call('HGETALL', KEYS[2])
table.insert(result, 1, 'OK')
return result
