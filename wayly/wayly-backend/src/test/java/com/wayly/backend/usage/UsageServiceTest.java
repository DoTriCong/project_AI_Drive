package com.wayly.backend.usage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class UsageServiceTest {

    @Test
    void demTheoNgayGioVietNamVaDienSoKhongChoNgayTrong() {
        // 16/12/2026 18:00 UTC = 17/12/2026 01:00 giờ Việt Nam
        Clock clock = Clock.fixed(Instant.parse("2026-12-16T18:00:00Z"), ZoneOffset.UTC);
        UsageEventRepository repo = mock(UsageEventRepository.class);
        when(repo.findByCreatedAtGreaterThanEqual(any())).thenReturn(List.of(
                new UsageEvent("generate", Instant.parse("2026-12-16T17:30:00Z")),  // 17/12 00:30 VN
                new UsageEvent("edit", Instant.parse("2026-12-16T18:00:00Z")),      // 17/12 01:00 VN
                new UsageEvent("generate", Instant.parse("2026-12-15T10:00:00Z")))); // 15/12 17:00 VN
        var days = new UsageService(repo, clock).lastDays(3);
        assertEquals(3, days.size());
        assertEquals("2026-12-15", days.get(0).date());
        assertEquals(1, days.get(0).count());
        assertEquals(0, days.get(1).count());           // 16/12 không có lượt nào
        assertEquals("2026-12-17", days.get(2).date());
        assertEquals(2, days.get(2).count());
    }
}
