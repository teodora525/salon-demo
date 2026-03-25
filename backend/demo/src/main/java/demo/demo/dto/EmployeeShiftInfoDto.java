package demo.demo.dto;

import demo.demo.domain.enums.ShiftType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EmployeeShiftInfoDto {
    private UUID employeeId;
    private String name;
    private ShiftType shiftType;
    private boolean defaultAssignment; // true = from ShiftAssignment, false = ShiftOverride
}
