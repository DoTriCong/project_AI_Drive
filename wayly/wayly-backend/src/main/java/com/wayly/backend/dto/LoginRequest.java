package com.wayly.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Hãy nhập email") @Size(max = 254, message = "Email quá dài") String email,
        @NotBlank(message = "Hãy nhập mật khẩu") @Size(max = 200, message = "Mật khẩu quá dài") String password) {

    @Override
    public String toString() {
        return "LoginRequest[email=" + email + "]";
    }
}
