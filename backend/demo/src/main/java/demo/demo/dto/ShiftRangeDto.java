package demo.demo.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
public class ShiftRangeDto {
    private LocalDate date;
    private LocalTime start;
    private LocalTime end;
}
