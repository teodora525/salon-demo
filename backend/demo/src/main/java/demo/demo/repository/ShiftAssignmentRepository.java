package demo.demo.repository;

import demo.demo.domain.Employee;
import demo.demo.domain.ShiftAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface ShiftAssignmentRepository extends JpaRepository<ShiftAssignment, Long> {

    Optional<ShiftAssignment> findByEmployeeAndDayOfWeek(Employee employee, DayOfWeek dayOfWeek);

    Optional<ShiftAssignment> findByEmployeeIdAndDayOfWeek(Long employeeId, DayOfWeek dayOfWeek);

    @Query("""
        select sa from ShiftAssignment sa
        join fetch sa.employee e
        where sa.dayOfWeek = :dayOfWeek
        order by e.lastName, e.name
    """)
    List<ShiftAssignment> findAllForDay(DayOfWeek dayOfWeek);
}
