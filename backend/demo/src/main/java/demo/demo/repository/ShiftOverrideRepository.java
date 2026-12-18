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

    Optional<ShiftOverride> findByIdAndSalonId(UUID id, UUID salonId);

    Optional<ShiftOverride> findBySalonIdAndEmployeeIdAndDate(UUID salonId, UUID employeeId, LocalDate date);

    List<ShiftOverride> findBySalonIdAndEmployeeIdAndDateBetween(UUID salonId, UUID employeeId, LocalDate from, LocalDate to);

    List<ShiftOverride> findBySalonIdAndDateBetween(UUID salonId, LocalDate from, LocalDate to);

    List<ShiftOverride> findBySalonIdAndDate(UUID salonId, LocalDate date);

    List<ShiftOverride> findBySalonIdAndShiftDefinitionId(UUID salonId, UUID shiftDefinitionId);

    @Modifying
    @Transactional
    void deleteBySalonIdAndDate(UUID salonId, LocalDate date);
}
