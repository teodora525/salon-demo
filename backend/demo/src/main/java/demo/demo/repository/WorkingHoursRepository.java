package demo.demo.repository;

import demo.demo.domain.Employee;
import demo.demo.domain.WorkingHours;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

public interface WorkingHoursRepository extends JpaRepository<WorkingHours, Long> {
    Optional<WorkingHours> findByEmployeeAndDayOfWeek(Employee employee, DayOfWeek dayOfWeek);
    List<WorkingHours> findAllByEmployee(Employee employee);
}