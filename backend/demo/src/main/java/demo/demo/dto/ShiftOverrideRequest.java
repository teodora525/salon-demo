package demo.demo.dto;

import demo.demo.domain.enums.ShiftType;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Getter
@Setter
public class ShiftOverrideRequest {
    private UUID id;
    private UUID employeeId;
    private LocalDate date;
    private ShiftType shiftType;
    private UUID shiftDefinitionId;
    private LocalTime customStartTime;
    private LocalTime customEndTime;
}
