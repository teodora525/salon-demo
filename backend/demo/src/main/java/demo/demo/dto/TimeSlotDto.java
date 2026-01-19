package demo.demo.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class TimeSlotDto {
    private LocalDateTime start;
    private LocalDateTime end;

    private int overlappingCount;

    public TimeSlotDto() {}

    public TimeSlotDto(LocalDateTime start, LocalDateTime end, int overlappingCount) {
        this.start = start;
        this.end = end;
        this.overlappingCount = overlappingCount;
    }
}
