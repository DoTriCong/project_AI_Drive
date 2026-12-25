package com.wayly.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wayly.backend.dto.GenerateRequest;
import com.wayly.backend.dto.ItineraryResult;
import com.wayly.backend.llm.LlmClient;
import com.wayly.backend.llm.LlmException;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ItineraryServiceTest {

    private static final String VALID = """
            {"destination":"Đà Lạt","summary":"s","days":[
              {"day":7,"title":"Ngày 1","items":[
                {"time":"08:00","place":"A","activity":"x","estimatedCostVnd":100000},
                {"time":"12:00","place":"B","activity":"y","estimatedCostVnd":200000}]},
              {"day":9,"title":"Ngày 2","items":[
                {"time":"09:00","place":"C","activity":"z","estimatedCostVnd":300000}]}
            ],"tips":["t"]}
            """;

    private final ObjectMapper mapper = new ObjectMapper();

    private GenerateRequest request(int days, long budget) {
        return new GenerateRequest("Đà Lạt", days, budget, 2, "cà phê");
    }

    @Test
    void tinhLaiChiPhiVaDanhSoLaiNgay() {
        ItineraryService service = new ItineraryService((s, u, schema) -> VALID, mapper);

        ItineraryResult result = service.generate(request(2, 500_000));

        assertEquals(600_000, result.totalCostVnd());
        assertTrue(result.overBudget());
        assertEquals(100_000, result.overByVnd());
        assertEquals(1, result.itinerary().days().get(0).day());
        assertEquals(2, result.itinerary().days().get(1).day());
        assertEquals(300_000, result.itinerary().days().get(0).dayCostVnd());
        assertFalse(result.warnings().isEmpty());
    }

    @Test
    void khongCanhBaoKhiTrongNganSach() {
        ItineraryService service = new ItineraryService((s, u, schema) -> VALID, mapper);

        ItineraryResult result = service.generate(request(2, 1_000_000));

        assertFalse(result.overBudget());
        assertTrue(result.warnings().isEmpty());
    }

    @Test
    void thuLaiKhiJsonSaiRoiThanhCong() {
        AtomicInteger calls = new AtomicInteger();
        LlmClient fake = (s, u, schema) -> calls.incrementAndGet() == 1 ? "khong phai json" : VALID;
        ItineraryService service = new ItineraryService(fake, mapper);

        ItineraryResult result = service.generate(request(2, 1_000_000));

        assertEquals(2, calls.get());
        assertEquals(2, result.itinerary().days().size());
    }

    @Test
    void boCuocSauBaLanSai() {
        AtomicInteger calls = new AtomicInteger();
        LlmClient fake = (s, u, schema) -> {
            calls.incrementAndGet();
            return "{}";
        };
        ItineraryService service = new ItineraryService(fake, mapper);

        assertThrows(LlmException.class, () -> service.generate(request(2, 1_000_000)));
        assertEquals(ItineraryService.MAX_ATTEMPTS, calls.get());
    }

    @Test
    void thuLaiKhiThieuTruongHoacSaiKieu() {
        String thieuDiaDiem = VALID.replace("\"place\":\"A\",", "");
        String chiPhiLaChuoi = VALID.replace(":100000}", ":\"100000\"}");
        String thieuTips = VALID.replace(",\"tips\":[\"t\"]", "");
        for (String bad : new String[] {thieuDiaDiem, chiPhiLaChuoi, thieuTips}) {
            AtomicInteger calls = new AtomicInteger();
            LlmClient fake = (s, u, schema) -> calls.incrementAndGet() == 1 ? bad : VALID;

            new ItineraryService(fake, mapper).generate(request(2, 1_000_000));

            assertEquals(2, calls.get(), bad);
        }
    }

    @Test
    void tuChoiKhiSaiSoNgay() {
        ItineraryService service = new ItineraryService((s, u, schema) -> VALID, mapper);

        // VALID chỉ có 2 ngày nhưng yêu cầu 3 ngày
        assertThrows(LlmException.class, () -> service.generate(request(3, 1_000_000)));
    }

    @Test
    void lichTrinhMauDocDuoc() {
        ItineraryService service = new ItineraryService((s, u, schema) -> VALID, mapper);

        ItineraryResult sample = service.sample();

        assertEquals("Đà Lạt", sample.itinerary().destination());
        assertTrue(sample.totalCostVnd() > 0);
    }

    @Test
    void tatCaLichTrinhMauDocDuocVaHopLe() {
        ItineraryService service = new ItineraryService((s, u, schema) -> VALID, mapper);

        for (String key : ItineraryService.SAMPLES.keySet()) {
            ItineraryResult sample = service.sample(key);
            assertFalse(sample.itinerary().days().isEmpty(), key);
            assertTrue(sample.totalCostVnd() > 0, key);
            assertFalse(sample.overBudget(), key + " không nên vượt ngân sách mẫu");
        }
    }

    @Test
    void tuChoiTenLichTrinhMauLa() {
        ItineraryService service = new ItineraryService((s, u, schema) -> VALID, mapper);

        assertThrows(InvalidInputException.class, () -> service.sample("../../application"));
    }
}
