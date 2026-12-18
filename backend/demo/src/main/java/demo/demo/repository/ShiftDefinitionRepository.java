package demo.demo.repository;

import demo.demo.domain.ShiftDefinition;
import demo.demo.domain.enums.ShiftType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ShiftDefinitionRepository extends JpaRepository<ShiftDefinition, UUID> {

    List<ShiftDefinition> findBySalonId(UUID salonId);

    List<ShiftDefinition> findBySalonIdAndActiveTrueOrderBySortOrderAscStartTimeAscNameAsc(UUID salonId);

    Optional<ShiftDefinition> findByIdAndSalonId(UUID id, UUID salonId);

    Optional<ShiftDefinition> findBySalonIdAndShiftType(UUID salonId, ShiftType shiftType);
}
