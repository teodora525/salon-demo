package demo.demo.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalTime;

@Getter
@Setter
public class SalonHoursUpsertDto {
    private boolean open;

    private LocalTime firstShiftStart;
    private LocalTime firstShiftEnd;

    private LocalTime secondShiftStart;
    private LocalTime secondShiftEnd;

    private String note;
}
