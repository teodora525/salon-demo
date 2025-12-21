package demo.demo.dto;

import demo.demo.enums.ShiftType;
import lombok.Getter;
import lombok.Setter;

import java.time.DayOfWeek;

@Getter
@Setter
public class WorkingHoursDto {
    private Long id;
    private Long employeeId;
    private DayOfWeek dayOfWeek;
    private ShiftType shift;
}
