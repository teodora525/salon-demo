package demo.demo.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "salon_special_days", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"date"})
})
public class SalonSpecialDay {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private LocalDate date;

    @Column(nullable = false)
    private boolean open = true;

    private LocalTime firstShiftStart;

    private LocalTime firstShiftEnd;

    private LocalTime secondShiftStart;

    private LocalTime secondShiftEnd;

    @Column(length = 255)
    private String note;
}
