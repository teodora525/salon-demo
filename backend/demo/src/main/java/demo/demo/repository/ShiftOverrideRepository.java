package demo.demo.repository;

import demo.demo.domain.ShiftOverride;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ShiftOverrideRepository extends JpaRepository<ShiftOverride, UUID> {

    Optional<ShiftOverride> findByEmployeeIdAndDate(UUID employeeId, LocalDate date);

    List<ShiftOverride> findByEmployeeIdAndDateBetween(UUID employeeId, LocalDate from, LocalDate to);
}
