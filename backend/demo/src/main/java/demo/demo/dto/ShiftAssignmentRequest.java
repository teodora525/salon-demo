package demo.demo.dto;

import demo.demo.domain.enums.ShiftType;
import lombok.Getter;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

@Getter
@Setter
public class ShiftAssignmentRequest {
    private UUID id;
    private UUID employeeId;
    private DayOfWeek dayOfWeek;
    private ShiftType shiftType;
    private UUID shiftDefinitionId;
    private LocalTime customStartTime;
    private LocalTime customEndTime;
}
