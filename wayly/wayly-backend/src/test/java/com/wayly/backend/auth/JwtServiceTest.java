package com.wayly.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.wayly.backend.config.AuthProperties;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef-test";

    private static AuthProperties props(String secret) {
        return new AuthProperties(secret, 60, "", "", 5, 15);
    }

    @Test
    void kyRoiKiemTraLaiDuocThongTin() {
        JwtService jwt = new JwtService(props(SECRET), new TestClock());
        var claims = jwt.verify(jwt.sign("a@b.vn", Role.ADMIN)).orElseThrow();
        assertEquals("a@b.vn", claims.email());
        assertEquals(Role.ADMIN, claims.role());
    }

    @Test
    void tokenHetHanBiTuChoi() {
        TestClock clock = new TestClock();
        JwtService jwt = new JwtService(props(SECRET), clock);
        String token = jwt.sign("a@b.vn", Role.USER);
        clock.advance(Duration.ofMinutes(61));
        assertTrue(jwt.verify(token).isEmpty());
    }

    @Test
    void tokenBiSuaPayloadBiTuChoi() {
        JwtService jwt = new JwtService(props(SECRET), new TestClock());
        String[] p = jwt.sign("a@b.vn", Role.USER).split("\\.");
        String evil = Base64.getUrlEncoder().withoutPadding().encodeToString(
                "{\"sub\":\"a@b.vn\",\"role\":\"ADMIN\",\"exp\":9999999999}".getBytes(StandardCharsets.UTF_8));
        assertTrue(jwt.verify(p[0] + "." + evil + "." + p[2]).isEmpty());
    }

    @Test
    void tokenKyBangKhoaKhacBiTuChoi() {
        TestClock clock = new TestClock();
        String token = new JwtService(props(SECRET), clock).sign("a@b.vn", Role.USER);
        assertTrue(new JwtService(props("another-secret-another-secret-123456"), clock).verify(token).isEmpty());
    }

    @Test
    void tokenAlgNoneVaRacBiTuChoi() {
        JwtService jwt = new JwtService(props(SECRET), new TestClock());
        String none = Base64.getUrlEncoder().withoutPadding().encodeToString(
                "{\"alg\":\"none\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        String body = jwt.sign("a@b.vn", Role.USER).split("\\.")[1];
        assertTrue(jwt.verify(none + "." + body + ".").isEmpty());
        assertTrue(jwt.verify("abc").isEmpty());
        assertTrue(jwt.verify(null).isEmpty());
        assertTrue(jwt.verify("a.b.c").isEmpty());
    }

    @Test
    void khoaQuaNganBiTuChoiKhiKhoiDong() {
        assertThrows(IllegalStateException.class, () -> new JwtService(props("short"), new TestClock()));
    }
}
