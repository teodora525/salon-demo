package demo.demo.repository;

import demo.demo.domain.Salon;
import demo.demo.domain.enums.SalonStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SalonRepository extends JpaRepository<Salon, UUID> {

    Optional<Salon> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<Salon> findByActiveTrueAndStatusIn(Collection<SalonStatus> statuses);

    Optional<Salon> findFirstByOrderByCreatedAtAsc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Salon s WHERE s.id = :id")
    Optional<Salon> findByIdForUpdate(@Param("id") UUID id);
}
