package demo.demo.domain;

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
@Table(name = "vacation_periods", indexes = {
        @Index(name = "idx_vacation_employee", columnList = "employee_id"),
        @Index(name = "idx_vacation_dates", columnList = "start_date,end_date")
})
public class VacationPeriod extends TenantScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @com.fasterxml.jackson.annotation.JsonProperty("employeeId")
    public UUID retrieveEmployeeIdForJson() {
        return employee != null ? employee.getId() : null;
    }

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(length = 255)
    private String note;
}
