package demo.demo.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * Singleton configuration entity for the salon.
 * Stores operational parameters including the BCrypt-hashed admin PIN.
 * Only one row should ever exist in this table.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "salon_configuration")
public class SalonConfiguration {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "salon_name", nullable = false, length = 100)
    private String salonName;

    /**
     * BCrypt hash of the master admin PIN.
     * Use BCryptPasswordEncoder.matches(rawPin, adminPinHash) for validation.
     */
    @Column(name = "admin_pin_hash", nullable = false, length = 100)
    private String adminPinHash;

    @Column(name = "max_workers_shift1")
    private Integer maxWorkersShift1;

    @Column(name = "max_workers_shift2")
    private Integer maxWorkersShift2;
}
