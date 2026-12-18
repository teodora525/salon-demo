package demo.demo.dto;

import lombok.Data;

import java.time.LocalTime;

@Data
public class ShiftDefinitionRequest {
    private String name;
    private LocalTime startTime;
    private LocalTime endTime;
    private String color;
}
