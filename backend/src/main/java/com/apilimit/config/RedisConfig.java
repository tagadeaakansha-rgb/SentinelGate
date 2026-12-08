package com.apilimit.config;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.script.DefaultRedisScript;

/**
 * Registers Redis Lua scripts for atomic Token Bucket rate limiting and concurrent request tracking.
 */
@Configuration
public class RedisConfig {

    @Bean
    @SuppressWarnings("rawtypes")
    public DefaultRedisScript<List> tokenBucketScript() {
        DefaultRedisScript<List> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("redis/token_bucket.lua"));
        script.setResultType(List.class);
        return script;
    }

    @Bean
    @SuppressWarnings("rawtypes")
    public DefaultRedisScript<List> concurrencyScript() {
        DefaultRedisScript<List> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("redis/concurrency.lua"));
        script.setResultType(List.class);
        return script;
    }
}
