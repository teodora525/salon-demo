package demo.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
@AllArgsConstructor
public class SalonHoursDto {
    private LocalDate date;
    private boolean open;

    private LocalTime firstShiftStart;
    private LocalTime firstShiftEnd;

    private LocalTime secondShiftStart;
    private LocalTime secondShiftEnd;

    private boolean override;
    private String note;
}

