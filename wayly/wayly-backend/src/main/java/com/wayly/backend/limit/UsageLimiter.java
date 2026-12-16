package com.wayly.backend.limit;

import com.wayly.backend.config.LimitProperties;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Giới hạn đơn giản trong bộ nhớ (F10): số lượt mỗi IP mỗi giờ và tổng số lượt mỗi ngày
 * để chặn lạm dụng và giữ chi phí API trong tầm kiểm soát. Mất dữ liệu khi khởi động lại.
 */
@Component
public class UsageLimiter {

    private static final long HOUR_MS = 3_600_000L;

    private final LimitProperties props;
    private final Map<String, Deque<Long>> hitsByIp = new HashMap<>();
    private LocalDate today = LocalDate.now();
    private int todayCount = 0;

    public UsageLimiter(LimitProperties props) {
        this.props = props;
    }

    public synchronized void check(String ip) {
        long now = System.currentTimeMillis();

        LocalDate date = LocalDate.now();
        if (!date.equals(today)) {
            today = date;
            todayCount = 0;
        }
        if (todayCount >= props.globalPerDay()) {
            throw new RateLimitException("Hệ thống đã đạt giới hạn sử dụng trong ngày. Hãy quay lại vào ngày mai.", 3600);
        }

        Deque<Long> hits = hitsByIp.computeIfAbsent(ip, k -> new ArrayDeque<>());
        while (!hits.isEmpty() && now - hits.peekFirst() > HOUR_MS) {
            hits.pollFirst();
        }
        if (hits.size() >= props.perIpPerHour()) {
            long retry = Math.max(1, (HOUR_MS - (now - hits.peekFirst())) / 1000);
            throw new RateLimitException("Bạn đã dùng quá số lượt cho phép trong 1 giờ. Hãy thử lại sau.", retry);
        }

        hits.addLast(now);
        todayCount++;

        if (hitsByIp.size() > 10_000) {
            hitsByIp.values().removeIf(d -> d.isEmpty() || now - d.peekLast() > HOUR_MS);
        }
    }
}
