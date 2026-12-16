package com.wayly.backend.dto;

import com.wayly.backend.model.Itinerary;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EditRequest(
        @NotNull(message = "Thiếu lịch trình hiện tại")
        Itinerary itinerary,

        @NotBlank(message = "Hãy nhập yêu cầu chỉnh sửa")
        @Size(max = 300, message = "Yêu cầu tối đa 300 ký tự")
        String instruction,

        @Min(value = 0, message = "Ngân sách không hợp lệ")
        @Max(value = 1_000_000_000L, message = "Ngân sách quá lớn")
        long budgetVnd) {
}
