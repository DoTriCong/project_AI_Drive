package com.wayly.backend.limit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.wayly.backend.config.LimitProperties;
import org.junit.jupiter.api.Test;

class UsageLimiterTest {

    @Test
    void chanKhiMotIpVuotSoLuotMoiGio() {
        UsageLimiter limiter = new UsageLimiter(new LimitProperties(2, 100));

        limiter.check("1.1.1.1");
        limiter.check("1.1.1.1");

        assertThrows(RateLimitException.class, () -> limiter.check("1.1.1.1"));
    }

    @Test
    void ipKhacKhongBiAnhHuong() {
        UsageLimiter limiter = new UsageLimiter(new LimitProperties(1, 100));

        limiter.check("1.1.1.1");

        assertDoesNotThrow(() -> limiter.check("2.2.2.2"));
    }

    @Test
    void chanKhiDatTranTrongNgay() {
        UsageLimiter limiter = new UsageLimiter(new LimitProperties(100, 2));

        limiter.check("1.1.1.1");
        limiter.check("2.2.2.2");

        assertThrows(RateLimitException.class, () -> limiter.check("3.3.3.3"));
    }
}
