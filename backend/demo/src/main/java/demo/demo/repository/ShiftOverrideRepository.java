package demo.demo.repository;

import demo.demo.domain.ShiftOverride;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ShiftOverrideRepository extends JpaRepository<ShiftOverride, Long> {

    Optional<ShiftOverride> findByEmployeeIdAndDate(Long employeeId, LocalDate date);

    @Query("""
        select so from ShiftOverride so
        join fetch so.employee e
        where e.id = :employeeId
          and so.date >= :from
          and so.date <= :to
        order by so.date
    """)
    List<ShiftOverride> findForEmployeeInRange(Long employeeId, LocalDate from, LocalDate to);
}
