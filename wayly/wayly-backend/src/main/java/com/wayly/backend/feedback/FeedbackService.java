package com.wayly.backend.feedback;

import com.wayly.backend.auth.AttemptLimiter;
import com.wayly.backend.auth.User;
import com.wayly.backend.service.InvalidInputException;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class FeedbackService {

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$");

    public record Item(Long id, String email, String message, java.time.Instant createdAt, boolean read) {
    }

    private final FeedbackRepository repo;
    private final Clock clock;
    private final AttemptLimiter limiter;

    public FeedbackService(FeedbackRepository repo, Clock clock) {
        this.repo = repo;
        this.clock = clock;
        this.limiter = new AttemptLimiter(5, Duration.ofHours(1), clock);
    }

    /** user có thể null (người dùng chưa đăng nhập); contactEmail là email liên hệ tuỳ chọn. */
    public void submit(String message, String contactEmail, User user, String ip) {
        limiter.check(ip);
        String text = message == null ? "" : message.trim();
        if (text.length() < 5 || text.length() > 1000) {
            throw new InvalidInputException("Góp ý cần từ 5 đến 1000 ký tự.");
        }
        String email = null;
        if (user != null) {
            email = user.getEmail();
        } else if (contactEmail != null && !contactEmail.isBlank()) {
            email = contactEmail.trim().toLowerCase();
            if (email.length() > 254 || !EMAIL.matcher(email).matches()) {
                throw new InvalidInputException("Email liên hệ chưa đúng định dạng.");
            }
        }
        limiter.record(ip);
        repo.save(new Feedback(email, text, clock.instant()));
    }

    public List<Item> latest() {
        return repo.findTop100ByOrderByCreatedAtDesc().stream()
                .map(f -> new Item(f.getId(), f.getEmail(), f.getMessage(), f.getCreatedAt(), f.isRead())).toList();
    }

    public void markRead(Long id) {
        Feedback f = repo.findById(id).orElseThrow(() -> new InvalidInputException("Không tìm thấy phản hồi."));
        f.markRead();
        repo.save(f);
    }

    public long unread() {
        return repo.countByReadFalse();
    }
}
