package demo.demo.controller;

import demo.demo.dto.SalonHoursDto;
import demo.demo.dto.SalonHoursUpsertDto;
import demo.demo.service.SalonHoursService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/salon-hours")
@CrossOrigin(origins = "http://localhost:4200")
public class SalonHoursController {

    private final SalonHoursService service;

    public SalonHoursController(SalonHoursService service) {
        this.service = service;
    }

    // ===== existing: for calendar =====
    // GET /api/salon-hours?date=2026-01-20
    @GetMapping
    public SalonHoursDto getForDate(@RequestParam("date")
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.getHoursForDate(date);
    }

    // ===== weekly template =====
    // GET /api/salon-hours/weekly
    @GetMapping("/weekly")
    public Map<DayOfWeek, SalonHoursDto> getWeekly() {
        return service.getWeekly();
    }

    // PUT /api/salon-hours/weekly/MONDAY
    @PutMapping("/weekly/{dayOfWeek}")
    public SalonHoursDto updateWeekly(@PathVariable DayOfWeek dayOfWeek,
                                      @RequestBody SalonHoursUpsertDto dto) {
        return service.updateWeekly(dayOfWeek, dto);
    }

    // ===== special day =====
    // POST /api/salon-hours/special?date=2026-01-20
    @PostMapping("/special")
    public SalonHoursDto upsertSpecial(@RequestParam("date")
                                       @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                       @RequestBody SalonHoursUpsertDto dto) {
        return service.upsertSpecialDay(date, dto);
    }

    // DELETE /api/salon-hours/special?date=2026-01-20
    @DeleteMapping("/special")
    public void deleteSpecial(@RequestParam("date")
                              @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        service.deleteSpecialDay(date);
    }
}
