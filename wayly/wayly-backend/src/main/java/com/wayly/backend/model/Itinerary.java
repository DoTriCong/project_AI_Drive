package com.wayly.backend.model;

import java.util.List;

/**
 * Lịch trình theo cấu trúc JSON (F03). LLM chỉ điền các trường thô;
 * dayCostVnd do backend tự tính lại (F05) nên không có trong schema gửi cho LLM.
 */
public record Itinerary(String destination, String summary, List<Day> days, List<String> tips) {

    public record Day(int day, String title, List<Item> items, long dayCostVnd) {
    }

    public record Item(String time, String place, String activity, long estimatedCostVnd) {
    }
}
