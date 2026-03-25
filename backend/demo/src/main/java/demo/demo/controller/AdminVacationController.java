package demo.demo.controller;

import demo.demo.domain.VacationPeriod;
import demo.demo.dto.VacationRequest;
import demo.demo.service.VacationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class AdminVacationController {

    private final VacationService vacationService;

    /** Used by the frontend to verify the admin PIN before opening protected UI. */
    @GetMapping("/api/admin/verify")
    public ResponseEntity<Void> verify() {
        return ResponseEntity.ok().build();
    }

    @PostMapping("/api/admin/employees/{employeeId}/vacations")
    public ResponseEntity<VacationPeriod> create(
            @PathVariable UUID employeeId,
            @Valid @RequestBody VacationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(vacationService.create(employeeId, request));
    }

    @DeleteMapping("/api/admin/vacations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        vacationService.delete(id);
    }
}
