package com.wayly.backend.web;

import com.wayly.backend.auth.AuthException;
import com.wayly.backend.auth.ConflictException;
import com.wayly.backend.auth.ForbiddenException;
import com.wayly.backend.limit.RateLimitException;
import com.wayly.backend.llm.LlmException;
import com.wayly.backend.service.InvalidInputException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    public record ApiError(String error, List<String> details) {
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> invalid(MethodArgumentNotValidException e) {
        List<String> details = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getDefaultMessage())
                .toList();
        return ResponseEntity.badRequest().body(new ApiError("Thông tin chưa hợp lệ", details));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new ApiError("Dữ liệu gửi lên không đúng định dạng", List.of()));
    }

    @ExceptionHandler(InvalidInputException.class)
    public ResponseEntity<ApiError> badInput(InvalidInputException e) {
        return ResponseEntity.badRequest().body(new ApiError(e.getMessage(), List.of()));
    }

    @ExceptionHandler(AuthException.class)
    public ResponseEntity<ApiError> unauthorized(AuthException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiError(e.getMessage(), List.of()));
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiError> forbidden(ForbiddenException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiError(e.getMessage(), List.of()));
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiError> conflict(ConflictException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(e.getMessage(), List.of()));
    }

    @ExceptionHandler(RateLimitException.class)
    public ResponseEntity<ApiError> rateLimited(RateLimitException e) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(e.retryAfterSeconds()))
                .body(new ApiError(e.getMessage(), List.of()));
    }

    @ExceptionHandler(LlmException.class)
    public ResponseEntity<ApiError> llm(LlmException e) {
        return ResponseEntity.status(e.httpStatus()).body(new ApiError(e.getMessage(), List.of()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> other(Exception e) {
        log.error("Lỗi không mong đợi", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError("Lỗi hệ thống. Hãy thử lại sau.", List.of()));
    }
}
