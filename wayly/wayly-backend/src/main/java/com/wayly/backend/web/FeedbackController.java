package com.wayly.backend.web;

import com.wayly.backend.auth.AuthService;
import com.wayly.backend.feedback.FeedbackService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    public record FeedbackRequest(@NotBlank(message = "Hãy nhập góp ý") @Size(max = 1000, message = "Góp ý tối đa 1000 ký tự") String message,
                                  @Size(max = 254, message = "Email quá dài") String email) {
    }

    private final AuthService auth;
    private final FeedbackService feedback;

    public FeedbackController(AuthService auth, FeedbackService feedback) {
        this.auth = auth;
        this.feedback = feedback;
    }

    @PostMapping
    public ResponseEntity<Map<String, String>> submit(@RequestHeader(value = "Authorization", required = false) String h,
                                                      @Valid @RequestBody FeedbackRequest req, HttpServletRequest http) {
        feedback.submit(req.message(), req.email(), auth.optionalUser(h).orElse(null), http.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "Cảm ơn bạn đã góp ý."));
    }
}
