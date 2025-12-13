package demo.demo.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalTime;

@Getter
@Setter
@Entity
@Table(name = "working_hours")
public class WorkingHours {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ZAPOSLENI NA KOG SE ODNOSI OVO RADNO VREME
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    // DAN U NEDELJI (PON, UTO, ...)
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DayOfWeek dayOfWeek;

    // POČETAK SMENE
    @Column(nullable = false)
    private LocalTime startTime;

    // KRAJ SMENE
    @Column(nullable = false)
    private LocalTime endTime;

}
