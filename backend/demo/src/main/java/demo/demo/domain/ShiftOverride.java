package demo.demo.domain;

import demo.demo.domain.enums.ShiftType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "shift_overrides", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"employee_id", "date"})
})
public class ShiftOverride extends TenantScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(nullable = false)
    private LocalDate date;

    @com.fasterxml.jackson.annotation.JsonProperty("employeeId")
    public UUID retrieveEmployeeIdForJson() {
        return employee != null ? employee.getId() : null;
    }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ShiftType shiftType;
}
