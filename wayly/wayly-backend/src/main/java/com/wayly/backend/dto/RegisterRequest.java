package com.wayly.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Hãy nhập email") @Size(max = 254, message = "Email quá dài") String email,
        @NotBlank(message = "Hãy nhập mật khẩu") @Size(min = 8, max = 72, message = "Mật khẩu từ 8 đến 72 ký tự") String password) {

    @Override
    public String toString() {
        return "RegisterRequest[email=" + email + "]";
    }
}
