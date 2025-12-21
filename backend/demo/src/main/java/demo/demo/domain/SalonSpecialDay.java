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

    @Column(name = "start_time")
    private LocalTime startTime; // može biti null ako open=false

    @Column(name = "end_time")
    private LocalTime endTime;   // može biti null ako open=false

    private String note;

    public SalonSpecialDay() {}

    public SalonSpecialDay(Long id, LocalDate date, boolean open, LocalTime startTime, LocalTime endTime, String note) {
        this.id = id;
        this.date = date;
        this.open = open;
        this.startTime = startTime;
        this.endTime = endTime;
        this.note = note;
    }
}
