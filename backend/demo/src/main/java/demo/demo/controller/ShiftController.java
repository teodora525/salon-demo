package demo.demo.controller;

import demo.demo.domain.Employee;
import demo.demo.domain.ShiftAssignment;
import demo.demo.domain.ShiftDefinition;
import demo.demo.domain.ShiftOverride;
import demo.demo.domain.enums.ShiftType;
import demo.demo.dto.ShiftAssignmentRequest;
import demo.demo.dto.ShiftDefinitionRequest;
import demo.demo.dto.ShiftOverrideRequest;
import demo.demo.exception.BusinessRuleException;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.ShiftAssignmentRepository;
import demo.demo.repository.ShiftDefinitionRepository;
import demo.demo.repository.ShiftOverrideRepository;
import demo.demo.security.TenantContext;
import demo.demo.service.SchedulingService;
import demo.demo.service.ShiftDefinitionService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/shifts")
@RequiredArgsConstructor
public class ShiftController {

    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final ShiftOverrideRepository shiftOverrideRepository;
    private final ShiftDefinitionRepository shiftDefinitionRepository;
    private final ShiftDefinitionService shiftDefinitionService;
    private final EmployeeRepository employeeRepository;
    private final SchedulingService schedulingService;

    // ── Shift Definitions (reusable shift templates) ─────────────────────────

    @GetMapping("/definitions")
    public List<ShiftDefinition> getDefinitions() {
        return shiftDefinitionService.listDefinitions();
    }

    @PostMapping("/definitions")
    public ResponseEntity<ShiftDefinition> createDefinition(@RequestBody ShiftDefinitionRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(shiftDefinitionService.create(req));
    }

    @PutMapping("/definitions/{id}")
    public ResponseEntity<ShiftDefinition> updateDefinition(
            @PathVariable UUID id,
            @RequestBody ShiftDefinitionRequest req) {
        return ResponseEntity.ok(shiftDefinitionService.update(id, req));
    }

    @DeleteMapping("/definitions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDefinition(@PathVariable UUID id) {
        shiftDefinitionService.delete(id);
    }

    // ── Weekly Assignments ───────────────────────────────────────────────────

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

        applyShiftPayload(
                salonId,
                req.getShiftType(),
                req.getShiftDefinitionId(),
                req.getCustomStartTime(),
                req.getCustomEndTime(),
                assignment
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(shiftAssignmentRepository.save(assignment));
    }

    // ── Date Overrides ───────────────────────────────────────────────────────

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

        applyShiftPayload(
                salonId,
                req.getShiftType(),
                req.getShiftDefinitionId(),
                req.getCustomStartTime(),
                req.getCustomEndTime(),
                override
        );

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

    // ── Shared payload resolution ────────────────────────────────────────────

    private void applyShiftPayload(
            UUID salonId,
            ShiftType shiftType,
            UUID shiftDefinitionId,
            LocalTime customStart,
            LocalTime customEnd,
            ShiftAssignment target) {
        ResolvedPayload p = resolvePayload(salonId, shiftType, shiftDefinitionId, customStart, customEnd);
        target.setShiftType(p.shiftType);
        target.setShiftDefinition(p.definition);
        target.setCustomStartTime(p.customStart);
        target.setCustomEndTime(p.customEnd);
    }

    private void applyShiftPayload(
            UUID salonId,
            ShiftType shiftType,
            UUID shiftDefinitionId,
            LocalTime customStart,
            LocalTime customEnd,
            ShiftOverride target) {
        ResolvedPayload p = resolvePayload(salonId, shiftType, shiftDefinitionId, customStart, customEnd);
        target.setShiftType(p.shiftType);
        target.setShiftDefinition(p.definition);
        target.setCustomStartTime(p.customStart);
        target.setCustomEndTime(p.customEnd);
    }

    private ResolvedPayload resolvePayload(
            UUID salonId,
            ShiftType shiftType,
            UUID shiftDefinitionId,
            LocalTime customStart,
            LocalTime customEnd) {

        if (shiftType == ShiftType.NOT_WORKING && shiftDefinitionId == null && customStart == null) {
            return new ResolvedPayload(ShiftType.NOT_WORKING, null, null, null);
        }

        if (shiftDefinitionId != null) {
            ShiftDefinition def = shiftDefinitionRepository.findByIdAndSalonId(shiftDefinitionId, salonId)
                    .orElseThrow(() -> new ResourceNotFoundException("ShiftDefinition", shiftDefinitionId));
            ShiftType effectiveType = def.getShiftType() != null ? def.getShiftType() : ShiftType.CUSTOM;
            return new ResolvedPayload(effectiveType, def, null, null);
        }

        if (customStart != null || customEnd != null) {
            if (customStart == null || customEnd == null || !customStart.isBefore(customEnd)) {
                throw new BusinessRuleException("Prilagođeno vreme smene mora imati validan početak pre kraja.");
            }
            return new ResolvedPayload(ShiftType.CUSTOM, null, customStart, customEnd);
        }

        ShiftType fallbackType = shiftType != null ? shiftType : ShiftType.NOT_WORKING;
        return new ResolvedPayload(fallbackType, null, null, null);
    }

    private record ResolvedPayload(
            ShiftType shiftType,
            ShiftDefinition definition,
            LocalTime customStart,
            LocalTime customEnd
    ) {}
}
