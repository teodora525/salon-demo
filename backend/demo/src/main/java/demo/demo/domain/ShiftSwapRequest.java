package demo.demo.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@Table(name="shift_swap_requests")
public class ShiftSwapRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate date;

    // ko traži zamenu
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_employee_id", nullable = false)
    private Employee fromEmployee;

    // sa kim želi da zameni
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_employee_id", nullable = false)
    private Employee toEmployee;

//    @Enumerated(EnumType.STRING)
//    @Column(nullable = false, length = 20)
//    private SwapStatus status = SwapStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    private String reason;

    // ko je odobrio/odbio (vlasnik)
    private String decidedBy;
    private LocalDateTime decidedAt;
}
