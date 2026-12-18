package demo.demo.dto;

import demo.demo.domain.enums.ShiftType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MonthViewDayDto {
    private LocalDate date;
    private boolean salonOpen;
    /** Which shifts the salon is running today (derived from shift times nullability). */
    private ShiftType activeShifts;
    /** True if there is a SalonSpecialDay record OR any ShiftOverride for this date. */
    private boolean overridden;

    /** Employees counted towards shift 1 (intersected with activeShifts). */
    private int shift1Count;
    /** Number of default (ShiftAssignment) employees on shift 1 for this day-of-week. */
    private int shift1Ideal;

    private int shift2Count;
    private int shift2Ideal;

    /** Total working employees vs default working employees for this day-of-week. */
    private int workingCount;
    private int workingIdeal;

    /** Global hard limits from SalonConfiguration. */
    private int maxShift1;
    private int maxShift2;

    /** All active non-admin employees with their effective shift for this date. */
    private List<EmployeeShiftInfoDto> employeeShifts;

    private boolean hasAppointments;

    private LocalTime salonOpenTime;
    private LocalTime salonCloseTime;

    private LocalTime firstShiftStart;
    private LocalTime firstShiftEnd;
    private LocalTime secondShiftStart;
    private LocalTime secondShiftEnd;
}
