package com.wayly.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GenerateRequest(
        @NotBlank(message = "Hãy nhập điểm đến")
        @Size(max = 100, message = "Điểm đến tối đa 100 ký tự")
        String destination,

        @Min(value = 1, message = "Số ngày từ 1 đến 10")
        @Max(value = 10, message = "Số ngày từ 1 đến 10")
        int days,

        @Min(value = 1, message = "Hãy nhập ngân sách lớn hơn 0")
        @Max(value = 1_000_000_000L, message = "Ngân sách quá lớn")
        long budgetVnd,

        @Min(value = 1, message = "Số người từ 1 đến 20")
        @Max(value = 20, message = "Số người từ 1 đến 20")
        int people,

        @Size(max = 300, message = "Sở thích tối đa 300 ký tự")
        String interests) {
}
