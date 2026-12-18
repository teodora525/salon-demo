package demo.demo.repository;

import demo.demo.domain.ShiftAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ShiftAssignmentRepository extends JpaRepository<ShiftAssignment, UUID> {

    List<ShiftAssignment> findBySalonId(UUID salonId);

    List<ShiftAssignment> findBySalonIdAndEmployeeId(UUID salonId, UUID employeeId);

    Optional<ShiftAssignment> findBySalonIdAndEmployeeIdAndDayOfWeek(UUID salonId, UUID employeeId, DayOfWeek dayOfWeek);

    List<ShiftAssignment> findBySalonIdAndShiftDefinitionId(UUID salonId, UUID shiftDefinitionId);
}
