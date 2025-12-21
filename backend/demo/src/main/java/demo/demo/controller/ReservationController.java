package demo.demo.controller;

import demo.demo.dto.ReservationDto;
import demo.demo.service.ReservationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reservations")
@CrossOrigin(origins = "http://localhost:4200")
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
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
