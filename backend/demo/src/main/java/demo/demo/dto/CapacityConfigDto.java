package demo.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CapacityConfigDto {
    private int maxWorkersShift1;
    private int maxWorkersShift2;
}
