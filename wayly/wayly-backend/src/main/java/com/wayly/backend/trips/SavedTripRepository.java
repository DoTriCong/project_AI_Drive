package com.wayly.backend.trips;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SavedTripRepository extends JpaRepository<SavedTrip, Long> {

    List<SavedTrip> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<SavedTrip> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    @Query("select t.userId, count(t) from SavedTrip t group by t.userId")
    List<Object[]> countGroupedByUser();
}
