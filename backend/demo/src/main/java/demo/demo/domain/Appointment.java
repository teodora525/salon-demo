package demo.demo.domain;

import demo.demo.domain.enums.AppointmentStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "appointments", indexes = {
        @Index(name = "idx_appt_employee_start", columnList = "employee_id,start_time"),
        @Index(name = "idx_appt_status", columnList = "status"),
        @Index(name = "idx_appt_start_time", columnList = "start_time")
})
public class Appointment extends TenantScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id", nullable = false)
    private Service service;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(nullable = false)
    private int baseDurationMinutes;

    @Column(nullable = false)
    private int adjustmentMinutes = 0;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal servicePriceAtBooking;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AppointmentStatus status = AppointmentStatus.SCHEDULED;

    @Column(columnDefinition = "TEXT")
    private String note;

    @Column(name = "unique_confirm_token", unique = true, length = 36, updatable = false)
    private String uniqueConfirmToken;

    @Version
    private Long version;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
        this.uniqueConfirmToken = UUID.randomUUID().toString();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public int getTotalDuration() {
        return baseDurationMinutes + adjustmentMinutes;
    }

    public LocalDateTime calculateEndTime() {
        return startTime.plusMinutes(getTotalDuration());
    }

    public void adjustDuration(int minutesDelta) {
        this.adjustmentMinutes += minutesDelta;
    }
}
