package com.wayly.backend.trips;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wayly.backend.auth.Role;
import com.wayly.backend.auth.User;
import com.wayly.backend.service.InvalidInputException;
import java.time.Clock;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class TripServiceTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private SavedTripRepository repo;
    private TripService service;
    private User user;

    @BeforeEach
    void setUp() throws Exception {
        repo = mock(SavedTripRepository.class);
        service = new TripService(repo, mapper, Clock.systemUTC());
        user = mock(User.class);
        when(user.getId()).thenReturn(7L);
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private com.fasterxml.jackson.databind.JsonNode result(String json) throws Exception {
        return mapper.readTree(json);
    }

    @Test
    void luuLichTrinhHopLeVaLayTieuDeTuDiemDen() throws Exception {
        var r = result("{\"itinerary\":{\"destination\":\"Đà Lạt\",\"days\":[{\"day\":1},{\"day\":2}]},\"totalCostVnd\":1750000}");
        var s = service.save(user, r, 2, null);
        assertEquals("Đà Lạt · 2 ngày", s.title());
        assertEquals(1_750_000L, s.totalCostVnd());
        ArgumentCaptor<SavedTrip> c = ArgumentCaptor.forClass(SavedTrip.class);
        verify(repo).save(c.capture());
        assertEquals(7L, c.getValue().getUserId());
    }

    @Test
    void tuChoiLichTrinhRongHoacSai() throws Exception {
        assertThrows(InvalidInputException.class, () -> service.save(user, result("{}"), 1, null));
        assertThrows(InvalidInputException.class, () -> service.save(user, result("[1]"), 1, null));
        assertThrows(InvalidInputException.class, () -> service.save(user,
                result("{\"itinerary\":{\"destination\":\"X\",\"days\":[]}}"), 1, null));
        verify(repo, never()).save(any());
    }

    @Test
    void tuChoiKhiDaDatToiDaSoLichTrinh() throws Exception {
        when(repo.countByUserId(7L)).thenReturn((long) TripService.MAX_TRIPS_PER_USER);
        var r = result("{\"itinerary\":{\"destination\":\"X\",\"days\":[{\"day\":1}]}}");
        assertThrows(InvalidInputException.class, () -> service.save(user, r, 1, null));
    }

    @Test
    void khongXemHayXoaDuocLichTrinhCuaNguoiKhac() {
        when(repo.findByIdAndUserId(5L, 7L)).thenReturn(Optional.empty());
        assertThrows(InvalidInputException.class, () -> service.get(user, 5L));
        assertThrows(InvalidInputException.class, () -> service.delete(user, 5L));
    }
}
