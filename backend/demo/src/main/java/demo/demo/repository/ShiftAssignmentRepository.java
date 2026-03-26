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

    List<ShiftAssignment> findByEmployeeId(UUID employeeId);

    Optional<ShiftAssignment> findByEmployeeIdAndDayOfWeek(UUID employeeId, DayOfWeek dayOfWeek);
}
