package demo.demo.domain;

import demo.demo.domain.enums.ShiftType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.DayOfWeek;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "shift_assignments", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"employee_id", "day_of_week"})
})
public class ShiftAssignment extends TenantScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 20)
    private DayOfWeek dayOfWeek;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ShiftType shiftType;

    @com.fasterxml.jackson.annotation.JsonProperty("employeeId")
    public UUID retrieveEmployeeIdForJson() {
        return employee != null ? employee.getId() : null;
    }
}
