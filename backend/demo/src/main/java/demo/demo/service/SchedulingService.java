package demo.demo.service;

import demo.demo.domain.Appointment;
import demo.demo.domain.Employee;
import demo.demo.domain.ShiftAssignment;
import demo.demo.domain.ShiftOverride;
import demo.demo.domain.enums.ShiftType;
import demo.demo.dto.AppointmentConflictInfo;
import demo.demo.exception.BusinessRuleException;
import demo.demo.repository.AppointmentRepository;
import demo.demo.repository.ShiftAssignmentRepository;
import demo.demo.repository.ShiftOverrideRepository;
import demo.demo.repository.VacationPeriodRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SchedulingService {

    private final ShiftAssignmentRepository shiftAssignmentRepository;
    private final ShiftOverrideRepository shiftOverrideRepository;
    private final VacationPeriodRepository vacationPeriodRepository;
    private final AppointmentRepository appointmentRepository;

    /**
     * Resolves the effective shift type for an employee on a given date.
     * Priority: ShiftOverride (date-specific) > ShiftAssignment (weekly pattern).
     * Returns NOT_WORKING if nothing is assigned.
     */
    public ShiftType resolveEffectiveShift(UUID employeeId, LocalDate date) {
        // 1. Check for a date-specific override first
        Optional<ShiftOverride> override = shiftOverrideRepository
                .findByEmployeeIdAndDate(employeeId, date);
        if (override.isPresent()) {
            return override.get().getShiftType();
        }

        // 2. Fall back to recurring weekly assignment
        Optional<ShiftAssignment> assignment = shiftAssignmentRepository
                .findByEmployeeIdAndDayOfWeek(employeeId, date.getDayOfWeek());
        if (assignment.isPresent()) {
            return assignment.get().getShiftType();
        }

        // 3. No shift configured = not working
        return ShiftType.NOT_WORKING;
    }

    /**
     * Validates that the number of overlapping active appointments does not exceed
     * the employee's maxConcurrentAppts limit. Rejects the booking if the limit is reached.
     */
    public void validateConcurrencyLimit(Employee employee, LocalDateTime startTime, int durationMinutes) {
        LocalDateTime endTime = startTime.plusMinutes(durationMinutes);
        LocalDate date = startTime.toLocalDate();

        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();

        List<Appointment> existing = appointmentRepository
                .findActiveByEmployeeAndDate(employee.getId(), dayStart, dayEnd);

        long activeOverlaps = existing.stream()
                .filter(a -> startTime.isBefore(a.calculateEndTime())
                        && a.getStartTime().isBefore(endTime))
                .count();

        if (activeOverlaps >= employee.getMaxConcurrentAppts()) {
            throw new BusinessRuleException(
                    "Employee has reached the maximum concurrent appointments limit of "
                            + employee.getMaxConcurrentAppts());
        }
    }

    /**
     * Validates that the employee has an assigned (working) shift on the requested date
     * and is not on vacation.
     */
    public void validateShiftCoverage(UUID employeeId, LocalDateTime appointmentTime) {
        LocalDate date = appointmentTime.toLocalDate();

        // Check vacation
        boolean onVacation = !vacationPeriodRepository
                .findActiveByEmployeeAndDate(employeeId, date).isEmpty();
        if (onVacation) {
            throw new demo.demo.exception.BusinessRuleException(
                    "Employee is on vacation on " + date);
        }

        // Check shift
        ShiftType effectiveShift = resolveEffectiveShift(employeeId, date);
        if (effectiveShift == ShiftType.NOT_WORKING) {
            throw new demo.demo.exception.BusinessRuleException(
                    "Employee has no shift assigned on " + date);
        }
    }

    /**
     * Detects overlapping appointments for the same employee on the same day
     * as the proposed new appointment. Returns conflict metadata for the UI
     * to stack them visually — does NOT reject the booking.
     */
    public List<AppointmentConflictInfo> detectConflicts(
            UUID employeeId,
            LocalDateTime proposedStart,
            int totalDurationMinutes) {

        LocalDateTime proposedEnd = proposedStart.plusMinutes(totalDurationMinutes);
        LocalDate date = proposedStart.toLocalDate();

        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();

        List<Appointment> existingAppointments = appointmentRepository
                .findActiveByEmployeeAndDate(employeeId, dayStart, dayEnd);

        return existingAppointments.stream()
                .filter(existing -> {
                    LocalDateTime existingEnd = existing.calculateEndTime();
                    // Two intervals overlap if: start1 < end2 AND start2 < end1
                    return proposedStart.isBefore(existingEnd)
                            && existing.getStartTime().isBefore(proposedEnd);
                })
                .map(existing -> new AppointmentConflictInfo(
                        existing.getId(),
                        existing.getStartTime(),
                        existing.calculateEndTime(),
                        existing.getService().getName(),
                        existing.getClient().getFirstName() + " " + existing.getClient().getLastName()
                ))
                .toList();
    }
}
