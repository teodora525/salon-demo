package demo.demo.controller;

import demo.demo.dto.SalonHoursDto;
import demo.demo.service.SalonHoursService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/salon-hours")
@CrossOrigin(origins = "http://localhost:4200")
public class SalonHoursController {

    private final SalonHoursService service;

    public SalonHoursController(SalonHoursService service) {
        this.service = service;
    }

    // GET /api/salon-hours?date=2025-12-21
    @GetMapping
    public SalonHoursDto getForDate(@RequestParam("date")
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.getHoursForDate(date);
    }
}
