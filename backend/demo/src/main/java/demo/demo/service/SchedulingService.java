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
import demo.demo.security.TenantContext;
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

    public ShiftType resolveEffectiveShift(UUID employeeId, LocalDate date) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        Optional<ShiftOverride> override = shiftOverrideRepository
                .findBySalonIdAndEmployeeIdAndDate(salonId, employeeId, date);
        if (override.isPresent()) {
            ShiftOverride o = override.get();
            if (o.getCustomStartTime() != null && o.getCustomEndTime() != null) {
                return ShiftType.CUSTOM;
            }
            if (o.getShiftDefinition() != null) {
                return o.getShiftDefinition().getShiftType() != null
                        ? o.getShiftDefinition().getShiftType()
                        : ShiftType.CUSTOM;
            }
            return o.getShiftType();
        }

        Optional<ShiftAssignment> assignment = shiftAssignmentRepository
                .findBySalonIdAndEmployeeIdAndDayOfWeek(salonId, employeeId, date.getDayOfWeek());
        if (assignment.isPresent()) {
            ShiftAssignment a = assignment.get();
            if (a.getCustomStartTime() != null && a.getCustomEndTime() != null) {
                return ShiftType.CUSTOM;
            }
            if (a.getShiftDefinition() != null) {
                return a.getShiftDefinition().getShiftType() != null
                        ? a.getShiftDefinition().getShiftType()
                        : ShiftType.CUSTOM;
            }
            return a.getShiftType();
        }

        return ShiftType.NOT_WORKING;
    }

    public void validateConcurrencyLimit(Employee employee, LocalDateTime startTime, int durationMinutes) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        LocalDateTime endTime = startTime.plusMinutes(durationMinutes);
        LocalDate date = startTime.toLocalDate();

        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();

        List<Appointment> existing = appointmentRepository
                .findActiveBySalonAndEmployeeAndDate(salonId, employee.getId(), dayStart, dayEnd);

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

    public void validateShiftCoverage(UUID employeeId, LocalDateTime appointmentTime) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        LocalDate date = appointmentTime.toLocalDate();

        boolean onVacation = !vacationPeriodRepository
                .findActiveBySalonAndEmployeeAndDate(salonId, employeeId, date).isEmpty();
        if (onVacation) {
            throw new BusinessRuleException("Employee is on vacation on " + date);
        }

        ShiftType effectiveShift = resolveEffectiveShift(employeeId, date);
        if (effectiveShift == ShiftType.NOT_WORKING) {
            throw new BusinessRuleException("Employee has no shift assigned on " + date);
        }
    }

    public List<AppointmentConflictInfo> detectConflicts(
            UUID employeeId,
            LocalDateTime proposedStart,
            int totalDurationMinutes) {

        UUID salonId = TenantContext.requireCurrentSalonId();
        LocalDateTime proposedEnd = proposedStart.plusMinutes(totalDurationMinutes);
        LocalDate date = proposedStart.toLocalDate();

        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();

        List<Appointment> existingAppointments = appointmentRepository
                .findActiveBySalonAndEmployeeAndDate(salonId, employeeId, dayStart, dayEnd);

        return existingAppointments.stream()
                .filter(existing -> {
                    LocalDateTime existingEnd = existing.calculateEndTime();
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
