package com.wayly.backend.llm;

/** Lỗi khi gọi LLM. Thông điệp được phép hiển thị cho người dùng, không chứa chi tiết nhạy cảm. */
public class LlmException extends RuntimeException {

    private final int httpStatus;

    public LlmException(String userMessage, int httpStatus) {
        super(userMessage);
        this.httpStatus = httpStatus;
    }

    public int httpStatus() {
        return httpStatus;
    }
}
