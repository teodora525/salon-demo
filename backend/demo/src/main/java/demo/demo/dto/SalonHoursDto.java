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
    private LocalTime startTime;
    private LocalTime endTime;
    private boolean override; // true ako je došlo iz special day
    private String note;
}
