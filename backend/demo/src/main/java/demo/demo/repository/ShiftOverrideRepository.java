package demo.demo.repository;

import demo.demo.domain.ShiftOverride;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ShiftOverrideRepository extends JpaRepository<ShiftOverride, UUID> {

    Optional<ShiftOverride> findByEmployeeIdAndDate(UUID employeeId, LocalDate date);

    List<ShiftOverride> findByEmployeeIdAndDateBetween(UUID employeeId, LocalDate from, LocalDate to);

    List<ShiftOverride> findByDateBetween(LocalDate from, LocalDate to);

    List<ShiftOverride> findByDate(LocalDate date);

    @Modifying
    @Transactional
    void deleteByDate(LocalDate date);
}
