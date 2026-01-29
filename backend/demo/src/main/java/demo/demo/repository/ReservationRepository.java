package demo.demo.repository;

import demo.demo.domain.Employee;
import demo.demo.domain.Reservation;
import demo.demo.dto.DailyRevenueDto;
import demo.demo.enums.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Query("""
    select r from Reservation r
    where r.startTime >= :dayStart and r.startTime < :dayEnd
      and r.status <> :cancelled
""")
    List<Reservation> findForDay(LocalDateTime dayStart, LocalDateTime dayEnd, ReservationStatus cancelled);

    @Query("""
    select r from Reservation r
    where r.employee.id = :employeeId
      and r.startTime >= :dayStart and r.startTime < :dayEnd
      and r.status <> :cancelled
""")
    List<Reservation> findForEmployeeDay(Long employeeId, LocalDateTime dayStart, LocalDateTime dayEnd, ReservationStatus cancelled);




//    REPORTS



    @Query(value = """
    select
      (r.start_time::date) as day,
      coalesce(sum(s.price), 0) as total
    from reservations r
    join services s on s.id = r.service_id
    where r.status = :status
      and r.start_time >= :from
      and r.start_time < :to
    group by day
    order by day
""", nativeQuery = true)
    List<Object[]> dailyRevenueNative(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("status") String status
    );


    @Query(value = """
    select
      e.id as employee_id,
      concat(e.name, ' ', e.last_name) as employee_name,
      count(r.id) as total
    from reservations r
    join employees e on e.id = r.employee_id
    where r.status = 'COMPLETED'
      and r.start_time >= :from
      and r.start_time < :to
    group by e.id, employee_name
    order by total desc
""", nativeQuery = true)
    List<Object[]> reservationCountByEmployee(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );


    @Query(value = """
    select
      s.id as service_id,
      s.name as service_name,
      coalesce(sum(s.price), 0) as total
    from reservations r
    join services s on s.id = r.service_id
    where r.status = 'COMPLETED'
      and r.start_time >= :from
      and r.start_time < :to
    group by s.id, s.name
    order by total desc
""", nativeQuery = true)
    List<Object[]> revenueByService(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to
    );

    @Query(value = """
    select
      extract(year from r.start_time) as y,
      extract(month from r.start_time) as m,
      coalesce(sum(s.price), 0) as total
    from reservations r
    join services s on s.id = r.service_id
    where r.status = 'COMPLETED'
      and r.start_time >= :from
      and r.start_time < :to
    group by y, m
    order by y, m
""", nativeQuery = true)
    List<Object[]> monthlyRevenueNative(@Param("from") LocalDateTime from,
                                        @Param("to") LocalDateTime to);


    @Query(value = """
    select
      e.id,
      concat(e.name, ' ', e.last_name) as employee_name,
      count(r.id) as cnt,
      coalesce(sum(s.price), 0) as total
    from reservations r
    join employees e on e.id = r.employee_id
    join services s on s.id = r.service_id
    where r.status = 'COMPLETED'
      and r.start_time >= :from
      and r.start_time < :to
    group by e.id, employee_name
    order by total desc
""", nativeQuery = true)
    List<Object[]> employeePerformanceNative(@Param("from") LocalDateTime from,
                                             @Param("to") LocalDateTime to);



//    sms podsetnik
    @Query("""
  select r from Reservation r
  where r.status = :status
    and r.smsReminderSent = false
    and r.client.phoneNumber is not null
    and r.client.phoneNumber <> ''
    and r.startTime between :from and :to
""")
    List<Reservation> findForSmsReminder(@Param("from") LocalDateTime from,
                                         @Param("to") LocalDateTime to,
                                         @Param("status") ReservationStatus status);

}
