package demo.demo.controller;

import demo.demo.domain.Employee;
import demo.demo.domain.ShiftAssignment;
import demo.demo.domain.ShiftOverride;
import demo.demo.domain.enums.ShiftType;
import demo.demo.dto.ShiftAssignmentRequest;
import demo.demo.dto.ShiftOverrideRequest;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.ShiftAssignmentRepository;
import demo.demo.repository.ShiftOverrideRepository;
import demo.demo.security.TenantContext;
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

    @GetMapping("/assignments/{employeeId}")
    public List<ShiftAssignment> getAssignments(@PathVariable(required = false) UUID employeeId) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        return shiftAssignmentRepository.findBySalonIdAndEmployeeId(salonId, employeeId);
    }

    @GetMapping("/assignments")
    public List<ShiftAssignment> getAllAssignments() {
        UUID salonId = TenantContext.requireCurrentSalonId();
        return shiftAssignmentRepository.findBySalonId(salonId);
    }

    @PostMapping("/assignments")
    public ResponseEntity<ShiftAssignment> upsertAssignment(@RequestBody ShiftAssignmentRequest req) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        Employee employee = employeeRepository.findByIdAndSalonId(req.getEmployeeId(), salonId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));

        ShiftAssignment assignment = new ShiftAssignment();
        shiftAssignmentRepository.findBySalonIdAndEmployeeIdAndDayOfWeek(salonId, req.getEmployeeId(), req.getDayOfWeek())
                .ifPresent(existing -> assignment.setId(existing.getId()));

        assignment.setSalonId(salonId);
        assignment.setEmployee(employee);
        assignment.setDayOfWeek(req.getDayOfWeek());
        assignment.setShiftType(req.getShiftType());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(shiftAssignmentRepository.save(assignment));
    }

    @GetMapping("/overrides/{employeeId}")
    public List<ShiftOverride> getOverrides(
            @PathVariable UUID employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        return shiftOverrideRepository.findBySalonIdAndEmployeeIdAndDateBetween(salonId, employeeId, from, to);
    }

    @GetMapping("/overrides")
    public List<ShiftOverride> getAllOverrides(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        return shiftOverrideRepository.findBySalonIdAndDateBetween(salonId, from, to);
    }

    @PostMapping("/overrides")
    public ResponseEntity<ShiftOverride> upsertOverride(@RequestBody ShiftOverrideRequest req) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        Employee employee = employeeRepository.findByIdAndSalonId(req.getEmployeeId(), salonId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));

        ShiftOverride override = new ShiftOverride();
        shiftOverrideRepository.findBySalonIdAndEmployeeIdAndDate(salonId, req.getEmployeeId(), req.getDate())
                .ifPresent(existing -> override.setId(existing.getId()));

        override.setSalonId(salonId);
        override.setEmployee(employee);
        override.setDate(req.getDate());
        override.setShiftType(req.getShiftType());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(shiftOverrideRepository.save(override));
    }

    @DeleteMapping("/overrides/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOverride(@PathVariable UUID id) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        ShiftOverride existing = shiftOverrideRepository.findByIdAndSalonId(id, salonId)
                .orElseThrow(() -> new ResourceNotFoundException("ShiftOverride", id));
        shiftOverrideRepository.delete(existing);
    }

    @GetMapping("/effective/{employeeId}")
    public ShiftType getEffectiveShift(
            @PathVariable UUID employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return schedulingService.resolveEffectiveShift(employeeId, date);
    }
}
