package com.wayly.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.wayly.backend.config.AuthProperties;
import com.wayly.backend.dto.AuthResponse;
import com.wayly.backend.limit.RateLimitException;
import com.wayly.backend.service.InvalidInputException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4); // mức thấp cho test nhanh
    private final TestClock clock = new TestClock();
    private UserRepository repo;
    private JwtService jwt;
    private AuthService service;

    @BeforeEach
    void setUp() {
        repo = mock(UserRepository.class);
        AuthProperties props = new AuthProperties("0123456789abcdef0123456789abcdef-test", 60, "", "", 3, 15);
        jwt = new JwtService(props, clock);
        service = new AuthService(repo, encoder, jwt, clock, props);
    }

    @Test
    void dangKyLuuMatKhauDaBamVaChuanHoaEmail() {
        service.register("  An@Example.COM ", "matkhau-du-dai", "1.1.1.1");
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(repo).save(saved.capture());
        assertEquals("an@example.com", saved.getValue().getEmail());
        assertEquals(Role.USER, saved.getValue().getRole());
        assertFalse(saved.getValue().getPasswordHash().contains("matkhau"));
        assertTrue(encoder.matches("matkhau-du-dai", saved.getValue().getPasswordHash()));
    }

    @Test
    void dangKyTuChoiEmailSaiMatKhauYeuVaEmailTrung() {
        assertThrows(InvalidInputException.class, () -> service.register("khong-phai-email", "matkhau-du-dai", "1.1.1.1"));
        assertThrows(InvalidInputException.class, () -> service.register("a@b.vn", "ngan", "1.1.1.1"));
        when(repo.existsByEmail("a@b.vn")).thenReturn(true);
        assertThrows(ConflictException.class, () -> service.register("a@b.vn", "matkhau-du-dai", "1.1.1.1"));
    }

    @Test
    void dangNhapDungTraTokenHopLe() {
        when(repo.findByEmail("a@b.vn")).thenReturn(Optional.of(
                new User("a@b.vn", encoder.encode("matkhau-du-dai"), Role.USER, clock.instant())));
        AuthResponse r = service.login("A@B.vn", "matkhau-du-dai", "1.1.1.1");
        assertEquals("USER", r.role());
        assertEquals("a@b.vn", jwt.verify(r.token()).orElseThrow().email());
    }

    @Test
    void dangNhapSaiVaEmailKhongTonTaiCungMotThongBao() {
        when(repo.findByEmail("a@b.vn")).thenReturn(Optional.of(
                new User("a@b.vn", encoder.encode("dung-mat-khau"), Role.USER, clock.instant())));
        when(repo.findByEmail(any())).thenAnswer(i -> "a@b.vn".equals(i.getArgument(0))
                ? Optional.of(new User("a@b.vn", encoder.encode("dung-mat-khau"), Role.USER, clock.instant()))
                : Optional.empty());
        var e1 = assertThrows(AuthException.class, () -> service.login("a@b.vn", "sai-mat-khau", "1.1.1.1"));
        var e2 = assertThrows(AuthException.class, () -> service.login("ghost@b.vn", "bat-ky-gi", "1.1.1.1"));
        assertEquals(e1.getMessage(), e2.getMessage());
    }

    @Test
    void khoaTamSauNhieuLanSaiVaTokenHopLeDocDuocThongTin() {
        when(repo.findByEmail(any())).thenReturn(Optional.empty());
        for (int i = 0; i < 3; i++) {
            assertThrows(AuthException.class, () -> service.login("a@b.vn", "sai-mat-khau", "1.1.1.1"));
        }
        assertThrows(RateLimitException.class, () -> service.login("a@b.vn", "sai-mat-khau", "1.1.1.1"));
        // IP khác vẫn thử được
        assertThrows(AuthException.class, () -> service.login("a@b.vn", "sai-mat-khau", "2.2.2.2"));
    }

    @Test
    void meYeuCauBearerTokenHopLe() {
        assertThrows(AuthException.class, () -> service.me(null));
        assertThrows(AuthException.class, () -> service.me("Bearer rac"));
        when(repo.findByEmail("a@b.vn")).thenReturn(Optional.of(
                new User("a@b.vn", "x", Role.ADMIN, clock.instant())));
        var info = service.me("Bearer " + jwt.sign("a@b.vn", Role.ADMIN));
        assertEquals("ADMIN", info.role());
    }
}
