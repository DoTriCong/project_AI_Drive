package com.wayly.backend.auth;

import com.wayly.backend.limit.RateLimitException;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Giới hạn số lần thử theo khoá (email+IP hoặc IP) trong một khoảng thời gian trượt. Lưu trong bộ nhớ. */
public class AttemptLimiter {

    private final int max;
    private final Duration window;
    private final Clock clock;
    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    public AttemptLimiter(int max, Duration window, Clock clock) {
        this.max = max;
        this.window = window;
        this.clock = clock;
    }

    /** Ném RateLimitException nếu khoá đã đạt giới hạn. */
    public void check(String key) {
        Deque<Long> q = hits.get(key);
        if (q == null) {
            return;
        }
        synchronized (q) {
            prune(q);
            if (q.size() >= max) {
                long wait = Math.max(1, q.peekFirst() + window.toMillis() - clock.millis()) / 1000 + 1;
                throw new RateLimitException("Bạn thử quá nhiều lần. Hãy đợi một lúc rồi thử lại.", wait);
            }
        }
    }

    public void record(String key) {
        Deque<Long> q = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            prune(q);
            q.addLast(clock.millis());
        }
    }

    public void reset(String key) {
        hits.remove(key);
    }

    private void prune(Deque<Long> q) {
        long cutoff = clock.millis() - window.toMillis();
        while (!q.isEmpty() && q.peekFirst() <= cutoff) {
            q.pollFirst();
        }
    }
}
