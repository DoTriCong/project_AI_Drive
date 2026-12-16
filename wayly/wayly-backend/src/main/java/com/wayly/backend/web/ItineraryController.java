package com.wayly.backend.web;

import com.wayly.backend.dto.EditRequest;
import com.wayly.backend.dto.GenerateRequest;
import com.wayly.backend.dto.ItineraryResult;
import com.wayly.backend.service.ItineraryService;
import com.wayly.backend.usage.UsageService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ItineraryController {

    private final ItineraryService service;
    private final UsageService usage;

    public ItineraryController(ItineraryService service, UsageService usage) {
        this.service = service;
        this.usage = usage;
    }

    @PostMapping("/itinerary")
    public ItineraryResult generate(@Valid @RequestBody GenerateRequest request) {
        ItineraryResult result = service.generate(request);
        usage.record("generate");
        return result;
    }

    @PostMapping("/itinerary/edit")
    public ItineraryResult edit(@Valid @RequestBody EditRequest request) {
        ItineraryResult result = service.edit(request);
        usage.record("edit");
        return result;
    }

    @GetMapping("/sample")
    public ItineraryResult sample(@RequestParam(name = "name", defaultValue = "dalat") String name) {
        return service.sample(name);
    }
}
