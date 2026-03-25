package demo.demo.repository;

import demo.demo.domain.SalonSpecialDay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SalonSpecialDayRepository extends JpaRepository<SalonSpecialDay, UUID> {

    Optional<SalonSpecialDay> findByDate(LocalDate date);

    List<SalonSpecialDay> findByDateBetween(LocalDate from, LocalDate to);

    @Modifying
    @Transactional
    void deleteByDate(LocalDate date);
}
