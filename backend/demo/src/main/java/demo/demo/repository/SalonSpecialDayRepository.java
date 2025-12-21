package demo.demo.repository;

import demo.demo.domain.SalonSpecialDay;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface SalonSpecialDayRepository extends JpaRepository<SalonSpecialDay, Long> {
    Optional<SalonSpecialDay> findByDate(LocalDate date);
}
