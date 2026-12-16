package com.wayly.backend.web;

import com.wayly.backend.auth.AuthService;
import com.wayly.backend.dto.AuthResponse;
import com.wayly.backend.dto.LoginRequest;
import com.wayly.backend.dto.RegisterRequest;
import com.wayly.backend.dto.UserInfo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@Valid @RequestBody RegisterRequest req, HttpServletRequest http) {
        auth.register(req.email(), req.password(), http.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Tạo tài khoản thành công."));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req, HttpServletRequest http) {
        return auth.login(req.email(), req.password(), http.getRemoteAddr());
    }

    @GetMapping("/me")
    public UserInfo me(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return auth.me(authorization);
    }
}
