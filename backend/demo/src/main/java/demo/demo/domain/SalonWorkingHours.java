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

    @Column(name = "start_time")
    private LocalTime startTime;

    @Column(name = "end_time")
    private LocalTime endTime;   // može biti null ako open=false

    public SalonWorkingHours() {}

    public SalonWorkingHours(Long id, DayOfWeek dayOfWeek, boolean open, LocalTime startTime, LocalTime endTime) {
        this.id = id;
        this.dayOfWeek = dayOfWeek;
        this.open = open;
        this.startTime = startTime;
        this.endTime = endTime;
    }
}
