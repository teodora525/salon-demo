package demo.demo.dto;

import demo.demo.enums.ShiftType;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class ShiftOverrideDto {
    private Long id;
    private Long employeeId;
    private LocalDate date;
    private ShiftType shift;
}
