package com.wayly.backend.web;

import com.wayly.backend.auth.AuthService;
import com.wayly.backend.auth.User;
import com.wayly.backend.auth.UserRepository;
import com.wayly.backend.config.LimitProperties;
import com.wayly.backend.feedback.FeedbackService;
import com.wayly.backend.trips.SavedTripRepository;
import com.wayly.backend.usage.UsageService;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Mọi API ở đây yêu cầu role ADMIN, kiểm tra lại từ CSDL ở mỗi yêu cầu. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    public record Overview(int aiCallsToday, int dailyLimit, long users, long newUsers7d, long savedTrips,
                           long unreadFeedback, List<UsageService.DayCount> usage7d) {
    }

    public record UserRow(String email, Instant createdAt, String role, int trips) {
    }

    private final AuthService auth;
    private final UserRepository users;
    private final SavedTripRepository trips;
    private final FeedbackService feedback;
    private final UsageService usage;
    private final LimitProperties limits;
    private final Clock clock;

    public AdminController(AuthService auth, UserRepository users, SavedTripRepository trips, FeedbackService feedback,
                           UsageService usage, LimitProperties limits, Clock clock) {
        this.auth = auth;
        this.users = users;
        this.trips = trips;
        this.feedback = feedback;
        this.usage = usage;
        this.limits = limits;
        this.clock = clock;
    }

    @GetMapping("/overview")
    public Overview overview(@RequestHeader(value = "Authorization", required = false) String h) {
        auth.requireAdmin(h);
        List<UsageService.DayCount> week = usage.lastDays(7);
        return new Overview(week.get(week.size() - 1).count(), limits.globalPerDay(), users.count(),
                users.countByCreatedAtGreaterThanEqual(clock.instant().minus(7, ChronoUnit.DAYS)),
                trips.count(), feedback.unread(), week);
    }

    @GetMapping("/users")
    public List<UserRow> users(@RequestHeader(value = "Authorization", required = false) String h,
                               @RequestParam(name = "q", defaultValue = "") String q) {
        auth.requireAdmin(h);
        Map<Long, Integer> tripCounts = new HashMap<>();
        trips.countGroupedByUser().forEach(r -> tripCounts.put((Long) r[0], ((Long) r[1]).intValue()));
        String query = q.trim().length() > 100 ? q.trim().substring(0, 100) : q.trim();
        return users.findByEmailContainingIgnoreCase(query, PageRequest.of(0, 200, Sort.by(Sort.Direction.DESC, "createdAt")))
                .map((User u) -> new UserRow(u.getEmail(), u.getCreatedAt(), u.getRole().name(),
                        tripCounts.getOrDefault(u.getId(), 0)))
                .getContent();
    }

    @GetMapping("/feedback")
    public List<FeedbackService.Item> feedback(@RequestHeader(value = "Authorization", required = false) String h) {
        auth.requireAdmin(h);
        return feedback.latest();
    }

    @PostMapping("/feedback/{id}/read")
    public ResponseEntity<Void> markRead(@RequestHeader(value = "Authorization", required = false) String h,
                                         @PathVariable Long id) {
        auth.requireAdmin(h);
        feedback.markRead(id);
        return ResponseEntity.noContent().build();
    }
}
