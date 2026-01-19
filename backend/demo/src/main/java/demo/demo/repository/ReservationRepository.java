package demo.demo.repository;

import demo.demo.domain.Employee;
import demo.demo.domain.Reservation;
import demo.demo.enums.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    // CREATE: preklapanje za radnika (ignoriši CANCELLED)
    @Query("""
        select (count(r) > 0) from Reservation r
        where r.employee = :employee
          and r.status <> :cancelled
          and :start < r.endTime
          and :end > r.startTime
    """)
    boolean existsOverlapping(Employee employee, LocalDateTime start, LocalDateTime end, ReservationStatus cancelled);

    // UPDATE: preklapanje, ali izuzmi samu rezervaciju po id
    @Query("""
        select (count(r) > 0) from Reservation r
        where r.employee = :employee
          and r.id <> :excludeId
          and r.status <> :cancelled
          and :start < r.endTime
          and :end > r.startTime
    """)
    boolean existsOverlappingExcludingId(Employee employee, Long excludeId,
                                         LocalDateTime start, LocalDateTime end,
                                         ReservationStatus cancelled);

    // za prikaz dnevnog rasporeda (sve rezervacije u tom danu)
    @Query("""
        select r from Reservation r
        where r.startTime >= :dayStart and r.startTime < :dayEnd
    """)
    List<Reservation> findForDay(LocalDateTime dayStart, LocalDateTime dayEnd);

    @Query("""
    select r from Reservation r
    where r.employee.id = :employeeId
      and r.startTime >= :dayStart and r.startTime < :dayEnd
      and r.status <> :cancelled
""")
    List<Reservation> findForEmployeeDay(Long employeeId, LocalDateTime dayStart, LocalDateTime dayEnd, ReservationStatus cancelled);

}
