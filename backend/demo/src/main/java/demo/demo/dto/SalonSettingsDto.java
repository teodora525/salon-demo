package demo.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SalonSettingsDto {

    // salon radi nedeljom? (ti želiš: false)
    private boolean worksSunday;

    // smena 1
    private LocalTime firstShiftStart;
    private LocalTime firstShiftEnd;

    // smena 2
    private LocalTime secondShiftStart;
    private LocalTime secondShiftEnd;
}
