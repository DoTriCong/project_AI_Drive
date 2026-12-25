package com.wayly.backend.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DotEnvTest {

    @Test
    void boQuaGhiChuVaGiaTriRongGiuNguyenKyTuDacBiet() {
        Map<String, Object> v = DotEnv.parse(List.of("\uFEFF# ghi chú", "A=x%7Mn+/=?", "B=", "C=\"có nháy\""));

        assertEquals(Map.of("A", "x%7Mn+/=?", "C", "có nháy"), v);
    }

    @Test
    void boCauHinhDbKhiConLaGiaTriMau() {
        Map<String, Object> v = DotEnv.parse(List.of(
                "DB_URL=jdbc:postgresql://HOST_CUA_NEON/neondb", "DB_USER=u", "DB_PASSWORD=p", "DDL_AUTO=update"));

        assertFalse(v.containsKey("DB_URL"));
        assertFalse(v.containsKey("DB_USER"));
        assertFalse(v.containsKey("DB_PASSWORD"));
        assertEquals("update", v.get("DDL_AUTO"));
    }

    @Test
    void giuCauHinhDbThat() {
        Map<String, Object> v = DotEnv.parse(List.of("DB_URL=jdbc:postgresql://ep-x.neon.tech/neondb", "DB_USER=u"));

        assertEquals("u", v.get("DB_USER"));
    }
}
