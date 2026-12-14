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

    Optional<Appointment> findByIdAndSalonId(UUID id, UUID salonId);

    List<Appointment> findBySalonIdAndEmployeeIdAndStartTimeBetween(
            UUID salonId, UUID employeeId, LocalDateTime from, LocalDateTime to);

    List<Appointment> findBySalonIdAndClientIdOrderByStartTimeDesc(UUID salonId, UUID clientId);

    @Query("SELECT a FROM Appointment a " +
           "JOIN FETCH a.client " +
           "JOIN FETCH a.employee " +
           "JOIN FETCH a.service " +
           "WHERE a.salonId = :salonId AND a.client.id = :clientId " +
           "ORDER BY a.startTime DESC")
    List<Appointment> findBySalonIdAndClientIdOrderByStartTimeDescEager(
            @Param("salonId") UUID salonId,
            @Param("clientId") UUID clientId);

    List<Appointment> findBySalonIdAndStartTimeBetween(UUID salonId, LocalDateTime from, LocalDateTime to);

    @Query("SELECT a FROM Appointment a " +
           "JOIN FETCH a.client " +
           "JOIN FETCH a.employee " +
           "JOIN FETCH a.service " +
           "WHERE a.salonId = :salonId AND a.startTime >= :from AND a.startTime < :to")
    List<Appointment> findBySalonIdAndStartTimeBetweenEager(
            @Param("salonId") UUID salonId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    List<Appointment> findBySalonIdAndStatus(UUID salonId, AppointmentStatus status);

    Optional<Appointment> findByUniqueConfirmToken(String token);

    @Query("SELECT a FROM Appointment a WHERE a.salonId = :salonId AND a.employee.id = :employeeId " +
            "AND a.startTime >= :dayStart AND a.startTime < :dayEnd " +
            "AND a.status NOT IN (demo.demo.domain.enums.AppointmentStatus.CANCELLED, " +
            "demo.demo.domain.enums.AppointmentStatus.NO_SHOW)")
    List<Appointment> findActiveBySalonAndEmployeeAndDate(
            @Param("salonId") UUID salonId,
            @Param("employeeId") UUID employeeId,
            @Param("dayStart") LocalDateTime dayStart,
            @Param("dayEnd") LocalDateTime dayEnd);

    @Query(value = """
        SELECT e.id AS employee_id,
               CONCAT(e.first_name, ' ', e.last_name) AS employee_name,
               COUNT(a.id) AS total
        FROM appointments a
        JOIN employees e ON e.id = a.employee_id
        WHERE a.salon_id = :salonId
          AND a.status = 'COMPLETED'
          AND a.start_time >= :from AND a.start_time < :to
        GROUP BY e.id, employee_name
        ORDER BY total DESC
    """, nativeQuery = true)
    List<Object[]> reservationCountByEmployee(@Param("salonId") UUID salonId,
                                              @Param("from") LocalDateTime from,
                                              @Param("to") LocalDateTime to);

    @Query(value = """
        SELECT s.id AS service_id,
               s.name AS service_name,
               COALESCE(SUM(a.service_price_at_booking), 0) AS total
        FROM appointments a
        JOIN services s ON s.id = a.service_id
        WHERE a.salon_id = :salonId
          AND a.status = 'COMPLETED'
          AND a.start_time >= :from AND a.start_time < :to
        GROUP BY s.id, s.name
        ORDER BY total DESC
    """, nativeQuery = true)
    List<Object[]> revenueByService(@Param("salonId") UUID salonId,
                                    @Param("from") LocalDateTime from,
                                    @Param("to") LocalDateTime to);
}
