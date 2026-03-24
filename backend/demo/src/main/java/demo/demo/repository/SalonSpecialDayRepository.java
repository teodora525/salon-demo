package demo.demo.repository;

import demo.demo.domain.SalonSpecialDay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SalonSpecialDayRepository extends JpaRepository<SalonSpecialDay, UUID> {

    Optional<SalonSpecialDay> findByDate(LocalDate date);
}
