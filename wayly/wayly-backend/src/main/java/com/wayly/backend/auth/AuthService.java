package com.wayly.backend.auth;

import com.wayly.backend.config.AuthProperties;
import com.wayly.backend.dto.AuthResponse;
import com.wayly.backend.dto.UserInfo;
import com.wayly.backend.service.InvalidInputException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");
    static final String BAD_LOGIN = "Email hoặc mật khẩu không đúng.";

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final Clock clock;
    private final AttemptLimiter loginLimiter;
    private final AttemptLimiter registerLimiter;
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt, Clock clock, AuthProperties props) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
        this.clock = clock;
        this.loginLimiter = new AttemptLimiter(props.maxFailedLogins(), Duration.ofMinutes(props.lockMinutes()), clock);
        this.registerLimiter = new AttemptLimiter(10, Duration.ofHours(1), clock);
        // Dùng để so sánh giả khi email không tồn tại, tránh lộ email nào đã đăng ký qua thời gian phản hồi.
        this.dummyHash = encoder.encode("wayly-dummy-password");
    }

    public void register(String rawEmail, String password, String ip) {
        registerLimiter.check(ip);
        registerLimiter.record(ip);
        String email = normalize(rawEmail);
        if (email.length() > 254 || !EMAIL.matcher(email).matches()) {
            throw new InvalidInputException("Email chưa đúng định dạng.");
        }
        if (password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidInputException("Mật khẩu cần từ 8 ký tự và không quá 72 byte.");
        }
        if (users.existsByEmail(email)) {
            throw new ConflictException("Email này đã được đăng ký.");
        }
        try {
            users.save(new User(email, encoder.encode(password), Role.USER, clock.instant()));
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Email này đã được đăng ký.");
        }
    }

    public AuthResponse login(String rawEmail, String password, String ip) {
        String email = normalize(rawEmail);
        String key = email + "|" + ip;
        loginLimiter.check(key);
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            loginLimiter.record(key); // BCrypt chỉ xét 72 byte đầu, mật khẩu dài hơn chắc chắn không phải mật khẩu đã đăng ký
            throw new AuthException(BAD_LOGIN);
        }
        User user = users.findByEmail(email).orElse(null);
        boolean ok = encoder.matches(password, user != null ? user.getPasswordHash() : dummyHash) && user != null;
        if (!ok) {
            loginLimiter.record(key);
            throw new AuthException(BAD_LOGIN);
        }
        loginLimiter.reset(key);
        return new AuthResponse(jwt.sign(user.getEmail(), user.getRole()), user.getEmail(), user.getRole().name());
    }

    /** Trả về tài khoản ứng với header Authorization, hoặc ném AuthException (401). */
    public User requireUser(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new AuthException("Bạn chưa đăng nhập.");
        }
        JwtService.Claims claims = jwt.verify(authorizationHeader.substring(7).trim())
                .orElseThrow(() -> new AuthException("Phiên đăng nhập không hợp lệ hoặc đã hết hạn."));
        // Đọc lại từ CSDL: tài khoản đã bị xoá hoặc đổi quyền thì token cũ không còn hiệu lực.
        return users.findByEmail(claims.email())
                .orElseThrow(() -> new AuthException("Tài khoản không còn tồn tại."));
    }

    public User requireAdmin(String authorizationHeader) {
        User user = requireUser(authorizationHeader);
        if (user.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Bạn không có quyền truy cập.");
        }
        return user;
    }

    public Optional<User> optionalUser(String authorizationHeader) {
        if (authorizationHeader == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(requireUser(authorizationHeader));
        } catch (AuthException e) {
            return Optional.empty();
        }
    }

    public UserInfo me(String authorizationHeader) {
        User user = requireUser(authorizationHeader);
        return new UserInfo(user.getEmail(), user.getRole().name());
    }

    private static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
