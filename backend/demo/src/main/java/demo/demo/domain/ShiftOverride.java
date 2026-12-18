package demo.demo.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import demo.demo.domain.enums.ShiftType;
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

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ShiftType shiftType;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "shift_definition_id")
    private ShiftDefinition shiftDefinition;

    @Column(name = "custom_start_time")
    private LocalTime customStartTime;

    @Column(name = "custom_end_time")
    private LocalTime customEndTime;

    @JsonProperty("employeeId")
    public UUID retrieveEmployeeIdForJson() {
        return employee != null ? employee.getId() : null;
    }

    @JsonProperty("shiftDefinitionId")
    public UUID retrieveShiftDefinitionIdForJson() {
        return shiftDefinition != null ? shiftDefinition.getId() : null;
    }

    @JsonProperty("shiftName")
    public String retrieveShiftNameForJson() {
        return shiftDefinition != null ? shiftDefinition.getName() : null;
    }

    @JsonProperty("shiftColor")
    public String retrieveShiftColorForJson() {
        return shiftDefinition != null ? shiftDefinition.getColor() : null;
    }
}
