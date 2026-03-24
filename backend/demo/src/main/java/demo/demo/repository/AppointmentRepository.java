package demo.demo.repository;

import demo.demo.domain.Appointment;
import demo.demo.domain.enums.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    List<Appointment> findByEmployeeIdAndStartTimeBetween(UUID employeeId, LocalDateTime from, LocalDateTime to);

    List<Appointment> findByClientIdOrderByStartTimeDesc(UUID clientId);

    List<Appointment> findByStartTimeBetween(LocalDateTime from, LocalDateTime to);

    List<Appointment> findByStatus(AppointmentStatus status);

    Optional<Appointment> findByUniqueConfirmToken(String token);

    @Query("SELECT a FROM Appointment a WHERE a.employee.id = :employeeId " +
            "AND a.startTime >= :dayStart AND a.startTime < :dayEnd " +
            "AND a.status NOT IN (demo.demo.domain.enums.AppointmentStatus.CANCELLED, " +
            "demo.demo.domain.enums.AppointmentStatus.NO_SHOW)")
    List<Appointment> findActiveByEmployeeAndDate(
            @Param("employeeId") UUID employeeId,
            @Param("dayStart") LocalDateTime dayStart,
            @Param("dayEnd") LocalDateTime dayEnd);
}
