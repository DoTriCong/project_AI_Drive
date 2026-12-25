package com.wayly.backend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class SecurityHeadersFilterTest {

    private final SecurityHeadersFilter filter = new SecurityHeadersFilter();

    private MockHttpServletResponse run(MockHttpServletRequest request) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Test
    void luonGanCspVaCacHeaderCoBan() throws Exception {
        MockHttpServletResponse res = run(new MockHttpServletRequest("GET", "/"));

        String csp = res.getHeader("Content-Security-Policy");
        assertTrue(csp.contains("default-src 'self'"));
        assertTrue(csp.contains("script-src 'self'"));
        assertTrue(csp.contains("frame-ancestors 'none'"));
        assertTrue(!csp.contains("unsafe-inline"), "không cho phép script/style inline");
        assertEquals("nosniff", res.getHeader("X-Content-Type-Options"));
        assertEquals("no-referrer", res.getHeader("Referrer-Policy"));
        assertNull(res.getHeader("Strict-Transport-Security"), "HTTP thường không gửi HSTS");
        assertNull(res.getHeader("Cache-Control"));
    }

    @Test
    void apiKhongDuocCacheVaHttpsCoHsts() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/itinerary");
        req.setSecure(true);

        MockHttpServletResponse res = run(req);

        assertEquals("no-store", res.getHeader("Cache-Control"));
        assertTrue(res.getHeader("Content-Security-Policy").contains("default-src 'none'"), "API chặn mọi tài nguyên");
        assertTrue(res.getHeader("Strict-Transport-Security").startsWith("max-age="));
    }
}
