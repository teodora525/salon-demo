package demo.demo.domain;

import demo.demo.enums.ShiftType;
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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DayOfWeek dayOfWeek;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ShiftType shift = ShiftType.FIRST;

    @Column(nullable = false)
    private LocalTime startTime;

    @Column(nullable = false)
    private LocalTime endTime;

    @PrePersist
    @PreUpdate
    private void applyShiftTimes() {
        if (shift == null) return;

        switch (shift) {
            case FIRST -> { // 08-14
                startTime = LocalTime.of(8, 0);
                endTime = LocalTime.of(14, 0);
            }
            case SECOND -> { // 14-20
                startTime = LocalTime.of(14, 0);
                endTime = LocalTime.of(20, 0);
            }
            case OFF -> { // formalno, ne koristimo, ali mora nešto u DB
                startTime = LocalTime.of(0, 0);
                endTime = LocalTime.of(0, 0);
            }
        }
    }
}
