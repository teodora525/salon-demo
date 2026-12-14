package demo.demo.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import demo.demo.security.TenantContext;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.Filter;

import java.util.UUID;

/**
 * Base class for all tenant-scoped entities.
 * Automatically assigns salonId from TenantContext before insert if not already set.
 */
@Getter
@Setter
@MappedSuperclass
@Filter(name = "salonFilter", condition = "salon_id = :salonId")
public abstract class TenantScopedEntity {

    @JsonIgnore
    @Column(name = "salon_id", nullable = false, updatable = false)
    private UUID salonId;

    @PrePersist
    protected void assignTenantOnPersist() {
        if (this.salonId == null) {
            this.salonId = TenantContext.requireCurrentSalonId();
        }
    }
}
