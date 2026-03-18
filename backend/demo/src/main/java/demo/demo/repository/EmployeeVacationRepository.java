package demo.demo.repository;

import demo.demo.domain.EmployeeVacation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface EmployeeVacationRepository extends JpaRepository<EmployeeVacation, Long> {

    List<EmployeeVacation> findByEmployeeId(Long employeeId);

    @Query("""
        select (count(v) > 0) from EmployeeVacation v
        where v.employee.id = :employeeId
          and :date between v.startDate and v.endDate
    """)
    boolean isOnVacation(@Param("employeeId") Long employeeId, @Param("date") LocalDate date);
}
