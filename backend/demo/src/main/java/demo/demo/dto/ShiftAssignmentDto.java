package demo.demo.dto;

import demo.demo.enums.ShiftType;
import lombok.Getter;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalDate;

@Getter
@Setter
public class ShiftAssignmentDto {
    private Long id;
    private Long employeeId;
    private String employeeName;
    private DayOfWeek dayOfWeek;
    private ShiftType shift;
}
