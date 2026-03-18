package demo.demo.controller;

import demo.demo.dto.ReservationDto;
import demo.demo.dto.ShiftRangeDto;
import demo.demo.dto.TimeSlotDto;
import demo.demo.service.ReservationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService service;

    public ReservationController(ReservationService service) {
        this.service = service;
    }

    // Za "board" ekran (sve rezervacije za datum)
    // GET /api/reservations/day?date=2025-12-21
    @GetMapping("/day")
    public List<ReservationDto> day(
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return service.findForDay(date);
    }

    @GetMapping("/{id}")
    public ReservationDto one(@PathVariable Long id) {
        return service.findDtoById(id);
    }

    @PostMapping
    public ReservationDto create(@RequestBody ReservationDto dto) {
        return service.createFromDto(dto);
    }

    @PutMapping("/{id}")
    public ReservationDto update(@PathVariable Long id, @RequestBody ReservationDto dto) {
        return service.updateFromDto(id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.cancel(id);   // umesto deleteById
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/employee-range")
    public ShiftRangeDto employeeRange(
            @RequestParam("employeeId") Long employeeId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return service.getEmployeeWorkingRange(employeeId, date);
    }

    // GET /api/reservations/slots?employeeId=1&serviceId=2&date=2025-12-21&step=30
    @GetMapping("/slots")
    public List<TimeSlotDto> slots(
            @RequestParam("employeeId") Long employeeId,
            @RequestParam("serviceId") Long serviceId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(value = "step", defaultValue = "30") int step
    ) {
        return service.getEmployeeSlots(employeeId, serviceId, date, step);
    }

    @PatchMapping("/{id}/cancel")
    public ReservationDto cancel(@PathVariable Long id) {
        return service.cancel(id);
    }

    @PatchMapping("/{id}/complete")
    public ReservationDto complete(@PathVariable Long id) {
        return service.complete(id);
    }

    // Public endpoint — accessible via SMS link (no auth required)
    @GetMapping("/confirm")
    public ResponseEntity<String> confirmByToken(@RequestParam("token") String token) {
        String message = service.confirmByToken(token);
        return ResponseEntity.ok(message);
    }

}
