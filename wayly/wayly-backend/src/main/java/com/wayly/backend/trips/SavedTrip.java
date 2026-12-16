package com.wayly.backend.trips;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "saved_trips", indexes = @Index(name = "idx_saved_trips_user", columnList = "user_id"))
public class SavedTrip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 100)
    private String destination;

    @Column(nullable = false)
    private int days;

    @Column(nullable = false)
    private int people;

    @Column(name = "total_cost_vnd", nullable = false)
    private long totalCostVnd;

    /** Toàn bộ ItineraryResult dạng JSON. */
    @Column(nullable = false, columnDefinition = "text")
    private String payload;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SavedTrip() {
    }

    public SavedTrip(Long userId, String title, String destination, int days, int people,
                     long totalCostVnd, String payload, Instant createdAt) {
        this.userId = userId;
        this.title = title;
        this.destination = destination;
        this.days = days;
        this.people = people;
        this.totalCostVnd = totalCostVnd;
        this.payload = payload;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getTitle() { return title; }
    public String getDestination() { return destination; }
    public int getDays() { return days; }
    public int getPeople() { return people; }
    public long getTotalCostVnd() { return totalCostVnd; }
    public String getPayload() { return payload; }
    public Instant getCreatedAt() { return createdAt; }
}
