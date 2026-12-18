package demo.demo.dto;

import demo.demo.domain.enums.ShiftType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalTime;
import java.util.UUID;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EmployeeShiftInfoDto {
    private UUID employeeId;
    private String name;
    private ShiftType shiftType;
    private boolean defaultAssignment; // true = from ShiftAssignment, false = ShiftOverride
    private UUID shiftDefinitionId;
    private String shiftName;
    private String shiftColor;
    private LocalTime startTime;
    private LocalTime endTime;
    private boolean customTime;
}
