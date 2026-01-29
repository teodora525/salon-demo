package demo.demo.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalTime;

@Entity
@Getter
@Setter
public class SalonSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private boolean worksSunday;

    private LocalTime firstShiftStart;
    private LocalTime firstShiftEnd;

    private LocalTime secondShiftStart;
    private LocalTime secondShiftEnd;
}
