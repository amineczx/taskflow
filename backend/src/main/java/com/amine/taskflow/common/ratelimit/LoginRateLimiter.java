package com.amine.taskflow.common.ratelimit;

import com.amine.taskflow.common.config.AppProperties;
import com.amine.taskflow.common.exception.TooManyRequestsException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Sliding window limit on login attempts, per client IP. The counters live in memory, which is
 * enough for a single instance; several instances would need a shared store.
 */
@Component
public class LoginRateLimiter {

    private final Map<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();
    private final int maxAttempts;
    private final Duration window;
    private final Clock clock;

    public LoginRateLimiter(AppProperties properties, Clock clock) {
        this.maxAttempts = properties.loginRateLimit().maxAttempts();
        this.window = properties.loginRateLimit().window();
        this.clock = clock;
    }

    /** Records an attempt, or rejects it when the client already used up the window. */
    public void acquire(String clientIp) {
        Instant now = clock.instant();
        // compute() makes the read-then-write atomic for one IP
        attempts.compute(clientIp, (ip, previous) -> {
            Deque<Instant> recent = previous == null ? new ArrayDeque<>() : previous;
            dropExpired(recent, now);
            if (recent.size() >= maxAttempts) {
                long retryAfter = Duration.between(now, recent.getFirst().plus(window)).toSeconds() + 1;
                throw new TooManyRequestsException(
                        "Trop de tentatives de connexion, réessayez dans quelques instants", retryAfter);
            }
            recent.addLast(now);
            return recent;
        });
    }

    @Scheduled(fixedDelay = 600_000)
    void evictIdleClients() {
        Instant now = clock.instant();
        attempts.keySet().forEach(ip -> attempts.computeIfPresent(ip, (key, recent) -> {
            dropExpired(recent, now);
            return recent.isEmpty() ? null : recent;
        }));
    }

    private void dropExpired(Deque<Instant> recent, Instant now) {
        while (!recent.isEmpty() && !recent.getFirst().plus(window).isAfter(now)) {
            recent.removeFirst();
        }
    }
}
