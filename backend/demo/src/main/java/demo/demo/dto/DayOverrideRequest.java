package demo.demo.dto;

import demo.demo.domain.enums.ShiftType;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Data
public class DayOverrideRequest {
    /** Dates to apply the override to. */
    private List<LocalDate> dates;

    /** Salon-level shift status. Null = don't change salon status (only update employees). */
    private ShiftType salonStatus;

    /** Optional explicit salon open/close times when overriding salon hours for a day. */
    private LocalTime salonOpenTime;
    private LocalTime salonCloseTime;

    /** Per-employee overrides. Null = don't change employee assignments. */
    private List<EmployeeShiftEntry> employeeShifts;

    @Data
    public static class EmployeeShiftEntry {
        private UUID employeeId;
        private ShiftType shiftType;
        private UUID shiftDefinitionId;
        private LocalTime customStartTime;
        private LocalTime customEndTime;
    }
}
