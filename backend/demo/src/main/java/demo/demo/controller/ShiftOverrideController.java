package demo.demo.controller;

import demo.demo.dto.ShiftOverrideDto;
import demo.demo.enums.ShiftType;
import demo.demo.service.ShiftOverrideService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/shift-overrides")
@CrossOrigin(origins = "http://localhost:4200")
public class ShiftOverrideController {

    private final ShiftOverrideService service;

    public ShiftOverrideController(ShiftOverrideService service) {
        this.service = service;
    }

    // GET /api/shift-overrides?employeeId=5&from=2025-12-01&to=2026-02-28
    @GetMapping
    public List<ShiftOverrideDto> list(
            @RequestParam("employeeId") Long employeeId,
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return service.getForEmployeeRange(employeeId, from, to);
    }

    // PUT /api/shift-overrides/employee/5?date=2025-12-25&shift=OFF
    @PutMapping("/employee/{employeeId}")
    public ShiftOverrideDto set(
            @PathVariable Long employeeId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam("shift") ShiftType shift
    ) {
        return service.setOverride(employeeId, date, shift);
    }

    // DELETE /api/shift-overrides/employee/5?date=2025-12-25
    @DeleteMapping("/employee/{employeeId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long employeeId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        service.deleteOverride(employeeId, date);
        return ResponseEntity.noContent().build();
    }
}
