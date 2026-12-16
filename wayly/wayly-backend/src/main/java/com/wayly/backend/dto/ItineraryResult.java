package com.wayly.backend.dto;

import com.wayly.backend.model.Itinerary;
import java.util.List;

public record ItineraryResult(
        Itinerary itinerary,
        long totalCostVnd,
        long budgetVnd,
        boolean overBudget,
        long overByVnd,
        List<String> warnings) {
}
