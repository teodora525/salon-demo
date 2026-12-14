package demo.demo.domain;

import demo.demo.domain.enums.SalonStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "salons", indexes = {
        @Index(name = "idx_salons_slug", columnList = "slug", unique = true),
        @Index(name = "idx_salons_status", columnList = "status")
})
public class Salon {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @Column(length = 30)
    private String phone;

    @Column(length = 255)
    private String address;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(nullable = false, length = 10)
    private String currency = "RSD";

    @Column(nullable = false, length = 50)
    private String timezone = "Europe/Belgrade";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SalonStatus status = SalonStatus.ACTIVE;

    @Column(name = "max_workers_shift1")
    private Integer maxWorkersShift1 = 3;

    @Column(name = "max_workers_shift2")
    private Integer maxWorkersShift2 = 3;

    @Column(name = "invoice_sequence", nullable = false)
    private Long invoiceSequence = 0L;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
