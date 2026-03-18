package demo.demo.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ShiftRangeDto {
    private LocalDate date;
    private LocalTime start;
    private LocalTime end;
    private String shift;
}
