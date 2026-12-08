package com.apilimit.config;

import java.util.concurrent.Executor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * Bounded async executor for non-blocking MySQL request log persistence.
 */
@Configuration
public class AsyncConfig {

    @Bean(name = "requestLogExecutor")
    public Executor requestLogExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(16);
        executor.setQueueCapacity(2000);
        executor.setThreadNamePrefix("log-writer-");
        executor.initialize();
        return executor;
    }
}
