package demo.demo.repository;

import demo.demo.domain.Employee;
import demo.demo.domain.Reservation;
import demo.demo.enums.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    @Query("""
        select count(r) > 0
        from Reservation r
        where r.employee = :employee
          and r.status <> :canceledStatus
          and :startTime < r.endTime
          and :endTime > r.startTime
    """)
    boolean existsOverlapping(Employee employee,
                              LocalDateTime startTime,
                              LocalDateTime endTime,
                              ReservationStatus canceledStatus);
}
