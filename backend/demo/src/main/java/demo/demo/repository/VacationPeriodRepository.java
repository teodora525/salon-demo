package demo.demo.repository;

import demo.demo.domain.VacationPeriod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface VacationPeriodRepository extends JpaRepository<VacationPeriod, UUID> {

    List<VacationPeriod> findByEmployeeId(UUID employeeId);

    @Query("SELECT v FROM VacationPeriod v WHERE v.employee.id = :employeeId " +
            "AND v.startDate <= :date AND v.endDate >= :date")
    List<VacationPeriod> findActiveByEmployeeAndDate(
            @Param("employeeId") UUID employeeId,
            @Param("date") LocalDate date);
}
