package com.wayly.backend.usage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "usage_events", indexes = @Index(name = "idx_usage_created", columnList = "created_at"))
public class UsageEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 16)
    private String kind;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected UsageEvent() {
    }

    public UsageEvent(String kind, Instant createdAt) {
        this.kind = kind;
        this.createdAt = createdAt;
    }

    public Instant getCreatedAt() { return createdAt; }
}
