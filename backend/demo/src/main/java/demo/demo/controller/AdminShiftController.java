package demo.demo.controller;

import demo.demo.dto.CapacityConfigDto;
import demo.demo.dto.DayOverrideRequest;
import demo.demo.dto.MonthViewDayDto;
import demo.demo.service.AdminShiftService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/schedule")
@RequiredArgsConstructor
public class AdminShiftController {

    private final AdminShiftService adminShiftService;

    /** Full month view — used by the admin calendar. */
    @GetMapping("/month-view")
    public List<MonthViewDayDto> getMonthView(
            @RequestParam int year,
            @RequestParam int month) {
        return adminShiftService.getMonthView(year, month);
    }

    /** Single-day view — used by the reservation board. */
    @GetMapping("/day-view")
    public MonthViewDayDto getDayView(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return adminShiftService.getDayView(date);
    }

    /** Apply salon-status and/or employee overrides to a set of dates. */
    @PostMapping("/apply-override")
    public ResponseEntity<Void> applyOverride(@RequestBody DayOverrideRequest req) {
        adminShiftService.applyOverride(req);
        return ResponseEntity.ok().build();
    }

    /** Reset a set of dates to default (deletes SalonSpecialDay + all ShiftOverrides). */
    @PostMapping("/reset")
    public ResponseEntity<Void> resetDays(@RequestBody List<LocalDate> dates) {
        adminShiftService.resetDays(dates);
        return ResponseEntity.ok().build();
    }

    /** Returns which of the given dates have active (non-cancelled) appointments. */
    @PostMapping("/conflicts")
    public List<LocalDate> checkConflicts(@RequestBody List<LocalDate> dates) {
        return adminShiftService.datesWithAppointments(dates);
    }

    @GetMapping("/capacity")
    public CapacityConfigDto getCapacity() {
        return adminShiftService.getCapacity();
    }

    @PostMapping("/capacity")
    public CapacityConfigDto saveCapacity(@RequestBody CapacityConfigDto dto) {
        return adminShiftService.saveCapacity(dto);
    }
}
