package demo.demo.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "salon_working_hours", uniqueConstraints = {
        @UniqueConstraint(name = "uk_salon_working_hours_salon_dow", columnNames = {"salon_id", "day_of_week"})
})
public class SalonWorkingHours extends TenantScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 20)
    private DayOfWeek dayOfWeek;

    @Column(nullable = false)
    private boolean open = true;

    private LocalTime firstShiftStart;

    private LocalTime firstShiftEnd;

    private LocalTime secondShiftStart;

    private LocalTime secondShiftEnd;

    @Column(length = 255)
    private String note;
}
