package com.wayly.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.wayly.backend.config.AuthProperties;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class AuthServiceAdminTest {

    private final TestClock clock = new TestClock();
    private final UserRepository repo = mock(UserRepository.class);
    private final AuthProperties props = new AuthProperties("0123456789abcdef0123456789abcdef-test", 60, "", "", 5, 15);
    private final JwtService jwt = new JwtService(props, clock);
    private final AuthService service = new AuthService(repo, new BCryptPasswordEncoder(4), jwt, clock, props);

    @Test
    void chiAdminMoiQuaDuocRequireAdmin() {
        when(repo.findByEmail("u@b.vn")).thenReturn(Optional.of(new User("u@b.vn", "x", Role.USER, clock.instant())));
        when(repo.findByEmail("a@b.vn")).thenReturn(Optional.of(new User("a@b.vn", "x", Role.ADMIN, clock.instant())));
        assertThrows(ForbiddenException.class, () -> service.requireAdmin("Bearer " + jwt.sign("u@b.vn", Role.USER)));
        assertEquals("a@b.vn", service.requireAdmin("Bearer " + jwt.sign("a@b.vn", Role.ADMIN)).getEmail());
    }

    @Test
    void tokenGhiAdminNhungTrongCsdlLaUserThiBiChan() {
        // Token cũ còn ghi ADMIN nhưng tài khoản đã bị hạ quyền: phải dựa vào CSDL.
        when(repo.findByEmail("a@b.vn")).thenReturn(Optional.of(new User("a@b.vn", "x", Role.USER, clock.instant())));
        assertThrows(ForbiddenException.class, () -> service.requireAdmin("Bearer " + jwt.sign("a@b.vn", Role.ADMIN)));
    }

    @Test
    void thieuTokenLaChuaDangNhapVaOptionalUserKhongNemLoi() {
        assertThrows(AuthException.class, () -> service.requireUser(null));
        assertTrue(service.optionalUser(null).isEmpty());
        assertTrue(service.optionalUser("Bearer rac").isEmpty());
    }
}
