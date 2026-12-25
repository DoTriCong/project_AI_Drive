package com.wayly.backend.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wayly.backend.dto.EditRequest;
import com.wayly.backend.dto.GenerateRequest;
import com.wayly.backend.dto.ItineraryResult;
import com.wayly.backend.llm.LlmClient;
import com.wayly.backend.llm.LlmException;
import com.wayly.backend.model.Itinerary;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

@Service
public class ItineraryService {

    private static final Logger log = LoggerFactory.getLogger(ItineraryService.class);

    static final int MAX_ATTEMPTS = 3;          // 1 lần gọi + 2 lần thử lại khi JSON sai
    static final int MAX_DAYS = 10;
    static final int MAX_ITEMS_PER_DAY = 15;
    static final int MAX_EDIT_JSON_CHARS = 30_000;
    static final long MAX_ITEM_COST = 10_000_000_000L;

    private final LlmClient llm;
    private final ObjectMapper mapper;
    private final JsonNode schema;

    public ItineraryService(LlmClient llm, ObjectMapper mapper) {
        this.llm = llm;
        this.mapper = mapper;
        this.schema = readJson("itinerary-schema.json");
    }

    /** F02: tạo lịch trình mới. */
    public ItineraryResult generate(GenerateRequest request) {
        String user = PromptFactory.generate(request);
        Itinerary itinerary = callWithRetry(user, request.days());
        return finish(itinerary, request.budgetVnd(), List.of());
    }

    /** F06: chỉnh lịch trình bằng câu lệnh tự nhiên. */
    public ItineraryResult edit(EditRequest request) {
        Itinerary current = request.itinerary();
        try {
            validate(current, 0);
        } catch (InvalidItineraryException e) {
            throw new InvalidInputException("Lịch trình gửi lên không hợp lệ: " + e.getMessage());
        }
        String json;
        try {
            json = mapper.writeValueAsString(normalize(current));
        } catch (JsonProcessingException e) {
            throw new InvalidInputException("Lịch trình gửi lên không hợp lệ.");
        }
        if (json.length() > MAX_EDIT_JSON_CHARS) {
            throw new InvalidInputException("Lịch trình quá dài để chỉnh sửa.");
        }
        String user = PromptFactory.edit(json, request.instruction(), request.budgetVnd());
        Itinerary edited = callWithRetry(user, 0);
        return finish(edited, request.budgetVnd(), List.of());
    }

    /** Các lịch trình mẫu có sẵn (F09). Khóa nằm trong danh sách cố định nên không thể đọc file tùy ý. */
    static final java.util.Map<String, Long> SAMPLES = java.util.Map.of(
            "dalat", 5_000_000L,
            "danang", 8_000_000L,
            "hanoi", 4_000_000L);

    /** F09: lịch trình mẫu dùng khi API lỗi hoặc để thử giao diện. */
    public ItineraryResult sample(String key) {
        String k = key == null ? "dalat" : key.trim().toLowerCase(java.util.Locale.ROOT);
        Long budget = SAMPLES.get(k);
        if (budget == null) {
            throw new InvalidInputException("Không có lịch trình mẫu này.");
        }
        try (InputStream in = new ClassPathResource("samples/sample-" + k + ".json").getInputStream()) {
            Itinerary it = mapper.readValue(in, Itinerary.class);
            return finish(it, budget, List.of("Đây là lịch trình mẫu, không phải kết quả từ AI."));
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được lịch trình mẫu", e);
        }
    }

    public ItineraryResult sample() {
        return sample("dalat");
    }

    // ---- nội bộ ----

    /** expectedDays > 0: bắt buộc đúng số ngày. 0: chấp nhận 1..MAX_DAYS ngày. */
    private Itinerary callWithRetry(String baseUser, int expectedDays) {
        String user = baseUser;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            String raw = llm.complete(PromptFactory.SYSTEM, user, schema);
            try {
                JsonNode json = mapper.readTree(raw);
                SchemaValidator.firstError(json, schema).ifPresent(error -> {
                    throw new InvalidItineraryException(error);
                });
                Itinerary it = mapper.treeToValue(json, Itinerary.class);
                validate(it, expectedDays);
                return it;
            } catch (JsonProcessingException | InvalidItineraryException e) {
                // Chỉ log loại lỗi: thông điệp của Jackson có thể trích nguyên văn nội dung phản hồi.
                boolean semantic = e instanceof InvalidItineraryException;
                String reason = semantic ? truncate(String.valueOf(e.getMessage()), 200) : "JSON sai định dạng";
                log.warn("Lần {}/{}: phản hồi không hợp lệ ({})", attempt, MAX_ATTEMPTS,
                        semantic ? reason : e.getClass().getSimpleName());
                user = baseUser + "\n\nLần trả lời trước không hợp lệ (" + reason
                        + "). Hãy trả lại JSON đúng schema.";
            }
        }
        throw new LlmException("Hệ thống chưa tạo được lịch trình hợp lệ. Hãy thử lại.", 502);
    }

    private void validate(Itinerary it, int expectedDays) {
        if (it == null || it.days() == null || it.days().isEmpty()) {
            throw new InvalidItineraryException("không có ngày nào");
        }
        int n = it.days().size();
        if (n > MAX_DAYS) {
            throw new InvalidItineraryException("quá " + MAX_DAYS + " ngày");
        }
        if (expectedDays > 0 && n != expectedDays) {
            throw new InvalidItineraryException("cần đúng " + expectedDays + " ngày nhưng có " + n);
        }
        for (Itinerary.Day d : it.days()) {
            if (d == null || d.items() == null || d.items().isEmpty()) {
                throw new InvalidItineraryException("có ngày không có mục nào");
            }
            if (d.items().size() > MAX_ITEMS_PER_DAY) {
                throw new InvalidItineraryException("một ngày có quá " + MAX_ITEMS_PER_DAY + " mục");
            }
            if (d.items().stream().anyMatch(Objects::isNull)) {
                throw new InvalidItineraryException("có mục trống");
            }
        }
    }

    /** Đánh số lại ngày, làm sạch chuỗi, chặn chi phí âm và tự tính chi phí từng ngày (F05). */
    private Itinerary normalize(Itinerary it) {
        List<Itinerary.Day> days = new ArrayList<>();
        int number = 1;
        for (Itinerary.Day d : it.days()) {
            List<Itinerary.Item> items = new ArrayList<>();
            long sum = 0;
            for (Itinerary.Item x : d.items()) {
                long cost = Math.min(Math.max(0, x.estimatedCostVnd()), MAX_ITEM_COST);
                items.add(new Itinerary.Item(nz(x.time()), nz(x.place()), nz(x.activity()), cost));
                sum += cost;
            }
            days.add(new Itinerary.Day(number++, nz(d.title()), items, sum));
        }
        List<String> tips = it.tips() == null
                ? List.of()
                : it.tips().stream().filter(Objects::nonNull).limit(10).toList();
        return new Itinerary(nz(it.destination()), nz(it.summary()), days, tips);
    }

    private ItineraryResult finish(Itinerary raw, long budgetVnd, List<String> extraWarnings) {
        Itinerary it = normalize(raw);
        long total = it.days().stream().mapToLong(Itinerary.Day::dayCostVnd).sum();
        boolean over = budgetVnd > 0 && total > budgetVnd;
        long overBy = over ? total - budgetVnd : 0;

        List<String> warnings = new ArrayList<>(extraWarnings);
        if (over) {
            warnings.add("Chi phí ước tính vượt ngân sách " + overBy + " VND. "
                    + "Bạn có thể nhờ AI giảm chi phí ở phần chỉnh sửa.");
        }
        return new ItineraryResult(it, total, budgetVnd, over, overBy, List.copyOf(warnings));
    }

    private JsonNode readJson(String name) {
        try (InputStream in = new ClassPathResource(name).getInputStream()) {
            return mapper.readTree(in);
        } catch (IOException e) {
            throw new IllegalStateException("Không đọc được " + name, e);
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }

    private static class InvalidItineraryException extends RuntimeException {
        InvalidItineraryException(String message) {
            super(message);
        }
    }
}
