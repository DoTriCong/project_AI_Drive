package com.wayly.backend.trips;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wayly.backend.auth.User;
import com.wayly.backend.service.InvalidInputException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class TripService {

    static final int MAX_TRIPS_PER_USER = 50;
    static final int MAX_PAYLOAD_CHARS = 200_000;

    public record Summary(Long id, String title, String destination, int days, int people,
                          long totalCostVnd, Instant createdAt) {
    }

    public record Detail(Long id, String title, int people, JsonNode result, Instant createdAt) {
    }

    private final SavedTripRepository repo;
    private final ObjectMapper mapper;
    private final Clock clock;

    public TripService(SavedTripRepository repo, ObjectMapper mapper, Clock clock) {
        this.repo = repo;
        this.mapper = mapper;
        this.clock = clock;
    }

    public Summary save(User user, JsonNode result, Integer people, String title) {
        if (result == null || !result.isObject()) {
            throw new InvalidInputException("Lịch trình không hợp lệ.");
        }
        JsonNode itinerary = result.path("itinerary");
        JsonNode days = itinerary.path("days");
        String destination = itinerary.path("destination").asText("").trim();
        if (!days.isArray() || days.isEmpty() || days.size() > 10 || destination.isEmpty() || destination.length() > 100) {
            throw new InvalidInputException("Lịch trình không hợp lệ.");
        }
        String payload = result.toString();
        if (payload.length() > MAX_PAYLOAD_CHARS) {
            throw new InvalidInputException("Lịch trình quá lớn để lưu.");
        }
        if (repo.countByUserId(user.getId()) >= MAX_TRIPS_PER_USER) {
            throw new InvalidInputException("Bạn đã lưu tối đa " + MAX_TRIPS_PER_USER + " lịch trình. Hãy xoá bớt.");
        }
        String name = title == null || title.isBlank() ? destination + " · " + days.size() + " ngày" : title.trim();
        if (name.length() > 120) {
            name = name.substring(0, 120);
        }
        int ppl = people == null ? 0 : Math.max(0, Math.min(people, 20));
        SavedTrip saved = repo.save(new SavedTrip(user.getId(), name, destination, days.size(), ppl,
                Math.max(0, result.path("totalCostVnd").asLong(0)), payload, clock.instant()));
        return summary(saved);
    }

    public List<Summary> list(User user) {
        return repo.findByUserIdOrderByCreatedAtDesc(user.getId()).stream().map(TripService::summary).toList();
    }

    public Detail get(User user, Long id) {
        SavedTrip t = repo.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new InvalidInputException("Không tìm thấy lịch trình."));
        try {
            return new Detail(t.getId(), t.getTitle(), t.getPeople(), mapper.readTree(t.getPayload()), t.getCreatedAt());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Dữ liệu lịch trình đã lưu bị hỏng (id " + id + ")", e);
        }
    }

    public void delete(User user, Long id) {
        SavedTrip t = repo.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new InvalidInputException("Không tìm thấy lịch trình."));
        repo.delete(t);
    }

    private static Summary summary(SavedTrip t) {
        return new Summary(t.getId(), t.getTitle(), t.getDestination(), t.getDays(), t.getPeople(),
                t.getTotalCostVnd(), t.getCreatedAt());
    }
}
