package com.wayly.backend.auth;

import com.wayly.backend.config.AuthProperties;
import java.time.Clock;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Tạo tài khoản admin đầu tiên từ biến môi trường ADMIN_EMAIL và ADMIN_PASSWORD (nếu có và chưa tồn tại). */
@Component
public class AdminBootstrap implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final AuthProperties props;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final Clock clock;

    public AdminBootstrap(AuthProperties props, UserRepository users, PasswordEncoder encoder, Clock clock) {
        this.props = props;
        this.users = users;
        this.encoder = encoder;
        this.clock = clock;
    }

    @Override
    public void run(String... args) {
        String email = props.adminEmail() == null ? "" : props.adminEmail().trim().toLowerCase(Locale.ROOT);
        String password = props.adminPassword();
        if (email.isEmpty() || password == null || password.isEmpty()) {
            return;
        }
        if (password.length() < 12) {
            log.warn("ADMIN_PASSWORD quá ngắn (cần ít nhất 12 ký tự): bỏ qua việc tạo admin.");
            return;
        }
        if (!users.existsByEmail(email)) {
            users.save(new User(email, encoder.encode(password), Role.ADMIN, clock.instant()));
            log.info("Đã tạo tài khoản admin");   // không ghi email vào log
        }
    }
}
