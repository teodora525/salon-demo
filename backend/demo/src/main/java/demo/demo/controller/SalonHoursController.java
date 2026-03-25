package demo.demo.controller;

import demo.demo.domain.SalonSpecialDay;
import demo.demo.domain.SalonWorkingHours;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.SalonSpecialDayRepository;
import demo.demo.repository.SalonWorkingHoursRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/salon-hours")
@RequiredArgsConstructor
public class SalonHoursController {

    private final SalonWorkingHoursRepository workingHoursRepository;
    private final SalonSpecialDayRepository specialDayRepository;

    // --- Working Hours (weekly pattern) ---

    @GetMapping
    public List<SalonWorkingHours> getAllWorkingHours() {
        return workingHoursRepository.findAll();
    }

    @GetMapping("/weekly")
    public Map<String, SalonWorkingHours> getWeekly() {
        Map<String, SalonWorkingHours> result = new LinkedHashMap<>();
        for (SalonWorkingHours h : workingHoursRepository.findAll()) {
            result.put(h.getDayOfWeek().name(), h);
        }
        return result;
    }

    @PutMapping("/weekly/{day}")
    public ResponseEntity<SalonWorkingHours> updateWeeklyDay(
            @PathVariable String day,
            @RequestBody SalonWorkingHours body) {
        DayOfWeek dayOfWeek = DayOfWeek.valueOf(day.toUpperCase());
        SalonWorkingHours hours = workingHoursRepository.findByDayOfWeek(dayOfWeek)
                .orElseGet(SalonWorkingHours::new);
        hours.setDayOfWeek(dayOfWeek);
        hours.setOpen(body.isOpen());
        hours.setFirstShiftStart(body.getFirstShiftStart());
        hours.setFirstShiftEnd(body.getFirstShiftEnd());
        hours.setSecondShiftStart(body.getSecondShiftStart());
        hours.setSecondShiftEnd(body.getSecondShiftEnd());
        hours.setNote(body.getNote());
        return ResponseEntity.ok(workingHoursRepository.save(hours));
    }

    @PostMapping
    public ResponseEntity<SalonWorkingHours> createOrUpdateWorkingHours(
            @RequestBody SalonWorkingHours hours) {
        // Upsert: if dayOfWeek already exists, update it
        workingHoursRepository.findByDayOfWeek(hours.getDayOfWeek())
                .ifPresent(existing -> hours.setId(existing.getId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(workingHoursRepository.save(hours));
    }

    // --- Special Days (date-specific overrides) ---

    @GetMapping("/special-days")
    public List<SalonSpecialDay> getAllSpecialDays() {
        return specialDayRepository.findAll();
    }

    @GetMapping("/special-days/{date}")
    public SalonSpecialDay getSpecialDay(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return specialDayRepository.findByDate(date)
                .orElseThrow(() -> new ResourceNotFoundException("SalonSpecialDay", date));
    }

    @PostMapping("/special-days")
    public ResponseEntity<SalonSpecialDay> createOrUpdateSpecialDay(@RequestBody SalonSpecialDay day) {
        specialDayRepository.findByDate(day.getDate())
                .ifPresent(existing -> day.setId(existing.getId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(specialDayRepository.save(day));
    }

    @DeleteMapping("/special-days/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSpecialDay(@PathVariable UUID id) {
        specialDayRepository.deleteById(id);
    }
}
