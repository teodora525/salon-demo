package demo.demo.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class ShiftSwapRequestCreateDto {
    private LocalDate date;
    private Long fromEmployeeId;
    private Long toEmployeeId;
    private String reason;
}
