package com.wayly.backend.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.wayly.backend.auth.AuthService;
import com.wayly.backend.trips.TripService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/trips")
public class TripController {

    public record SaveTripRequest(@NotNull(message = "Thiếu lịch trình") JsonNode result, Integer people,
                                  @Size(max = 120, message = "Tên tối đa 120 ký tự") String title) {
    }

    private final AuthService auth;
    private final TripService trips;

    public TripController(AuthService auth, TripService trips) {
        this.auth = auth;
        this.trips = trips;
    }

    @PostMapping
    public ResponseEntity<TripService.Summary> save(@RequestHeader(value = "Authorization", required = false) String h,
                                                    @Valid @RequestBody SaveTripRequest req) {
        var saved = trips.save(auth.requireUser(h), req.result(), req.people(), req.title());
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping
    public List<TripService.Summary> list(@RequestHeader(value = "Authorization", required = false) String h) {
        return trips.list(auth.requireUser(h));
    }

    @GetMapping("/{id}")
    public TripService.Detail get(@RequestHeader(value = "Authorization", required = false) String h, @PathVariable Long id) {
        return trips.get(auth.requireUser(h), id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@RequestHeader(value = "Authorization", required = false) String h, @PathVariable Long id) {
        trips.delete(auth.requireUser(h), id);
        return ResponseEntity.noContent().build();
    }
}
