-- Atomic Per-User Concurrent Request Limiter for Redis
-- KEYS[1] = concurrency counter key (e.g. rl:conc:clientA)
-- ARGV[1] = action ('ACQUIRE' or 'RELEASE')
-- ARGV[2] = max_concurrent
-- ARGV[3] = lease_ttl_seconds
-- Returns: { allowed (1|0), active_count (int) }

local key = KEYS[1]
local action = ARGV[1]
local max_concurrent = tonumber(ARGV[2])
local lease_ttl = tonumber(ARGV[3])

local current = tonumber(redis.call('GET', key) or '0')

if action == 'ACQUIRE' then
    if current < max_concurrent then
        local next_val = redis.call('INCR', key)
        redis.call('EXPIRE', key, lease_ttl)
        return { 1, next_val }
    else
        return { 0, current }
    end
elseif action == 'RELEASE' then
    if current > 1 then
        local next_val = redis.call('DECR', key)
        redis.call('EXPIRE', key, lease_ttl)
        return { 1, next_val }
    else
        redis.call('DEL', key)
        return { 1, 0 }
    end
end

return { 0, current }
