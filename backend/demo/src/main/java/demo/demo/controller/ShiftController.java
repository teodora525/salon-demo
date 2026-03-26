package demo.demo.controller;

import demo.demo.domain.Employee;
import demo.demo.domain.ShiftAssignment;
import demo.demo.domain.ShiftOverride;
import demo.demo.domain.enums.ShiftType;
import demo.demo.dto.ShiftAssignmentRequest;
import demo.demo.dto.ShiftOverrideRequest;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.ShiftAssignmentRepository;
import demo.demo.repository.ShiftOverrideRepository;
import demo.demo.service.SchedulingService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/shifts")
@RequiredArgsConstructor
public class ShiftController {

    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final ShiftOverrideRepository shiftOverrideRepository;
    private final EmployeeRepository employeeRepository;
    private final SchedulingService schedulingService;

    // --- Shift Assignments (weekly recurring) ---

    @GetMapping("/assignments/{employeeId}")
    public List<ShiftAssignment> getAssignments(@PathVariable(required=false) UUID employeeId) {
        return shiftAssignmentRepository.findByEmployeeId(employeeId);
    }
    @GetMapping("/assignments")
    public List<ShiftAssignment> getAllAssignments() {
        return shiftAssignmentRepository.findAll();
    }
    @PostMapping("/assignments")
    public ResponseEntity<ShiftAssignment> upsertAssignment(@RequestBody ShiftAssignmentRequest req) {
        Employee employee = employeeRepository.findById(req.getEmployeeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));

        ShiftAssignment assignment = new ShiftAssignment();
        shiftAssignmentRepository.findByEmployeeIdAndDayOfWeek(req.getEmployeeId(), req.getDayOfWeek())
                .ifPresent(existing -> assignment.setId(existing.getId()));

        assignment.setEmployee(employee);
        assignment.setDayOfWeek(req.getDayOfWeek());
        assignment.setShiftType(req.getShiftType());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(shiftAssignmentRepository.save(assignment));
    }

    // --- Shift Overrides (date-specific) ---

    @GetMapping("/overrides/{employeeId}")
    public List<ShiftOverride> getOverrides(
            @PathVariable UUID employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return shiftOverrideRepository.findByEmployeeIdAndDateBetween(employeeId, from, to);
    }

    @GetMapping("/overrides")
    public List<ShiftOverride> getAllOverrides(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return shiftOverrideRepository.findByDateBetween(from, to);
    }

    @PostMapping("/overrides")
    public ResponseEntity<ShiftOverride> upsertOverride(@RequestBody ShiftOverrideRequest req) {
        Employee employee = employeeRepository.findById(req.getEmployeeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));

        ShiftOverride override = new ShiftOverride();
        shiftOverrideRepository.findByEmployeeIdAndDate(req.getEmployeeId(), req.getDate())
                .ifPresent(existing -> override.setId(existing.getId()));

        override.setEmployee(employee);
        override.setDate(req.getDate());
        override.setShiftType(req.getShiftType());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(shiftOverrideRepository.save(override));
    }

    @DeleteMapping("/overrides/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOverride(@PathVariable UUID id) {
        shiftOverrideRepository.deleteById(id);
    }

    // --- Effective shift resolution ---

    @GetMapping("/effective/{employeeId}")
    public ShiftType getEffectiveShift(
            @PathVariable UUID employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return schedulingService.resolveEffectiveShift(employeeId, date);
    }
}

