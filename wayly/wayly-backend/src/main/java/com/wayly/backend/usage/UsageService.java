package com.wayly.backend.usage;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Ghi lại mỗi lần gọi AI thành công để thống kê theo ngày (giờ Việt Nam). */
@Service
public class UsageService {

    private static final Logger log = LoggerFactory.getLogger(UsageService.class);
    static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");

    public record DayCount(String date, int count) {
    }

    private final UsageEventRepository repo;
    private final Clock clock;

    public UsageService(UsageEventRepository repo, Clock clock) {
        this.repo = repo;
        this.clock = clock;
    }

    public void record(String kind) {
        try {
            repo.save(new UsageEvent(kind, clock.instant()));
        } catch (RuntimeException e) {
            // Thống kê hỏng không được làm hỏng việc tạo lịch trình của người dùng.
            log.warn("Không ghi được thống kê sử dụng: {}", e.getClass().getName());   // thông điệp lỗi CSDL có thể chứa dữ liệu
        }
    }

    /** Số lượt theo từng ngày, n ngày gần nhất, ngày cũ trước, hôm nay cuối cùng. */
    public List<DayCount> lastDays(int n) {
        LocalDate today = LocalDate.now(clock.withZone(VN));
        Map<LocalDate, Integer> counts = new HashMap<>();
        repo.findByCreatedAtGreaterThanEqual(today.minusDays(n - 1L).atStartOfDay(VN).toInstant())
                .forEach(e -> counts.merge(e.getCreatedAt().atZone(VN).toLocalDate(), 1, Integer::sum));
        List<DayCount> out = new ArrayList<>();
        for (int i = n - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            out.add(new DayCount(d.toString(), counts.getOrDefault(d, 0)));
        }
        return out;
    }
}
