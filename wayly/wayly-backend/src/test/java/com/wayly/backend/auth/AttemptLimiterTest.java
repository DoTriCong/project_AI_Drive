package com.wayly.backend.auth;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.wayly.backend.limit.RateLimitException;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class AttemptLimiterTest {

    @Test
    void chanSauKhiDatGioiHanVaMoLaiSauKhiHetCuaSo() {
        TestClock clock = new TestClock();
        AttemptLimiter limiter = new AttemptLimiter(2, Duration.ofMinutes(15), clock);
        limiter.record("k");
        limiter.record("k");
        assertThrows(RateLimitException.class, () -> limiter.check("k"));
        clock.advance(Duration.ofMinutes(16));
        assertDoesNotThrow(() -> limiter.check("k"));
    }

    @Test
    void khoaKhacKhongBiAnhHuongVaResetXoaDuocLichSu() {
        AttemptLimiter limiter = new AttemptLimiter(1, Duration.ofMinutes(15), new TestClock());
        limiter.record("a");
        assertDoesNotThrow(() -> limiter.check("b"));
        limiter.reset("a");
        assertDoesNotThrow(() -> limiter.check("a"));
    }
}
