package br.com.tacheon.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Janela fixa de um minuto, em memória. Com várias instâncias da API, cada uma conta separadamente:
 * nesse cenário, troque esta classe por um contador no Redis.
 */
@Component
public class RateLimiter {

    private static final int MAX_TRACKED_KEYS = 100_000;

    private final Cache<String, AtomicInteger> requestsByKey = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(1))
            .maximumSize(MAX_TRACKED_KEYS)
            .build();

    public boolean tryAcquire(String key, int limitPerMinute) {
        return requestsByKey.get(key, ignored -> new AtomicInteger()).incrementAndGet() <= limitPerMinute;
    }
}
