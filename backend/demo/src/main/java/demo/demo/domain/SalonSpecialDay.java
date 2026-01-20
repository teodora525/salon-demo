package demo.demo.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
@Entity
@Table(
        name = "salon_special_days",
        uniqueConstraints = @UniqueConstraint(columnNames = {"date"})
)
public class SalonSpecialDay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private boolean open = true;

    @Column(name = "first_shift_start")
    private LocalTime firstShiftStart;

    @Column(name = "first_shift_end")
    private LocalTime firstShiftEnd;

    @Column(name = "second_shift_start")
    private LocalTime secondShiftStart;

    @Column(name = "second_shift_end")
    private LocalTime secondShiftEnd;

    private String note;

    public SalonSpecialDay() {}

    public SalonSpecialDay(Long id,
                           LocalDate date,
                           boolean open,
                           LocalTime firstShiftStart,
                           LocalTime firstShiftEnd,
                           LocalTime secondShiftStart,
                           LocalTime secondShiftEnd,
                           String note) {
        this.id = id;
        this.date = date;
        this.open = open;
        this.firstShiftStart = firstShiftStart;
        this.firstShiftEnd = firstShiftEnd;
        this.secondShiftStart = secondShiftStart;
        this.secondShiftEnd = secondShiftEnd;
        this.note = note;
    }
}
