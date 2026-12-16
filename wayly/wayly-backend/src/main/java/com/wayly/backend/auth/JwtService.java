package com.wayly.backend.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wayly.backend.config.AuthProperties;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Tạo và kiểm tra JWT ký HS256. Chỉ chấp nhận đúng một thuật toán, nên không bị tấn công alg=none. */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Base64.Encoder ENC = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DEC = Base64.getUrlDecoder();
    private static final String HEADER =
            ENC.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    public record Claims(String email, Role role, Instant expiresAt) {
    }

    private final byte[] key;
    private final Duration ttl;
    private final Clock clock;

    public JwtService(AuthProperties props, Clock clock) {
        this.clock = clock;
        this.ttl = Duration.ofMinutes(props.tokenTtlMinutes());
        String secret = props.jwtSecret();
        if (secret == null || secret.isBlank()) {
            log.warn("JWT_SECRET chưa được đặt: dùng khoá ngẫu nhiên, mọi phiên đăng nhập sẽ mất khi khởi động lại. "
                    + "Hãy đặt JWT_SECRET (ít nhất 32 ký tự) khi deploy.");
            this.key = new byte[48];
            new SecureRandom().nextBytes(this.key);
        } else if (secret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET cần ít nhất 32 ký tự.");
        } else {
            this.key = secret.getBytes(StandardCharsets.UTF_8);
        }
    }

    public String sign(String email, Role role) {
        long now = clock.instant().getEpochSecond();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", email);
        payload.put("role", role.name());
        payload.put("iat", now);
        payload.put("exp", now + ttl.toSeconds());
        try {
            String body = ENC.encodeToString(MAPPER.writeValueAsBytes(payload));
            String data = HEADER + "." + body;
            return data + "." + ENC.encodeToString(hmac(data));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public Optional<Claims> verify(String token) {
        if (token == null) {
            return Optional.empty();
        }
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3 || !HEADER.equals(parts[0])) {
                return Optional.empty();
            }
            byte[] expected = hmac(parts[0] + "." + parts[1]);
            if (!MessageDigest.isEqual(expected, DEC.decode(parts[2]))) {
                return Optional.empty();
            }
            JsonNode node = MAPPER.readTree(DEC.decode(parts[1]));
            long exp = node.path("exp").asLong(0);
            String sub = node.path("sub").asText("");
            if (sub.isEmpty() || exp <= clock.instant().getEpochSecond()) {
                return Optional.empty();
            }
            return Optional.of(new Claims(sub, Role.valueOf(node.path("role").asText()), Instant.ofEpochSecond(exp)));
        } catch (IllegalArgumentException | IOException e) {
            return Optional.empty();
        }
    }

    private byte[] hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
