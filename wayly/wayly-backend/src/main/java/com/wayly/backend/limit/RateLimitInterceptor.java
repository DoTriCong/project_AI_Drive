package com.wayly.backend.limit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private final UsageLimiter limiter;

    public RateLimitInterceptor(UsageLimiter limiter) {
        this.limiter = limiter;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("POST".equals(request.getMethod())) {
            // Khi triển khai sau reverse proxy, bật server.forward-headers-strategy=framework để lấy đúng IP khách.
            limiter.check(request.getRemoteAddr());
        }
        return true;
    }
}
