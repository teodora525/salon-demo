package demo.demo.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalTime;

@Getter
@Setter
@Entity
@Table(
        name = "salon_working_hours",
        uniqueConstraints = @UniqueConstraint(columnNames = {"day_of_week"})
)
public class SalonWorkingHours {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 20)
    private DayOfWeek dayOfWeek;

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

    public SalonWorkingHours() {}

    public SalonWorkingHours(Long id,
                             DayOfWeek dayOfWeek,
                             boolean open,
                             LocalTime firstShiftStart,
                             LocalTime firstShiftEnd,
                             LocalTime secondShiftStart,
                             LocalTime secondShiftEnd,
                             String note) {
        this.id = id;
        this.dayOfWeek = dayOfWeek;
        this.open = open;
        this.firstShiftStart = firstShiftStart;
        this.firstShiftEnd = firstShiftEnd;
        this.secondShiftStart = secondShiftStart;
        this.secondShiftEnd = secondShiftEnd;
        this.note = note;
    }
}
