package demo.demo.repository;

import demo.demo.domain.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    @Query(value = """
        select
          (i.created_at::date) as day,
          coalesce(sum(i.total), 0) as total
        from invoices i
        where i.created_at >= :from
          and i.created_at < :to
        group by day
        order by day
    """, nativeQuery = true)
    List<Object[]> dailyRevenueNative(@Param("from") LocalDateTime from,
                                      @Param("to") LocalDateTime to);

    @Query(value = """
        select
          extract(year from i.created_at) as y,
          extract(month from i.created_at) as m,
          coalesce(sum(i.total), 0) as total
        from invoices i
        where i.created_at >= :from
          and i.created_at < :to
        group by y, m
        order by y, m
    """, nativeQuery = true)
    List<Object[]> monthlyRevenueNative(@Param("from") LocalDateTime from,
                                        @Param("to") LocalDateTime to);


    @Query(value = """
    select
      e.id as employee_id,
      concat(e.name, ' ', e.last_name) as employee_name,
      count(i.id) as cnt,
      coalesce(sum(i.total), 0) as revenue
    from invoices i
    join reservations r on r.id = i.reservation_id
    join employees e on e.id = r.employee_id
    where i.created_at >= :from
      and i.created_at < :to
    group by e.id, employee_name
    order by revenue desc
""", nativeQuery = true)
    List<Object[]> employeePerformanceNative(@Param("from") LocalDateTime from,
                                             @Param("to") LocalDateTime to);


    @Query(value = """
    select
      i.payment_method as method,
      count(i.id) as cnt,
      coalesce(sum(i.total), 0) as total
    from invoices i
    where i.created_at >= :from
      and i.created_at < :to
    group by i.payment_method
    order by total desc
""", nativeQuery = true)
    List<Object[]> paymentMethodStatsNative(@Param("from") LocalDateTime from,
                                            @Param("to") LocalDateTime to);




    @Query(value = """
  select
    coalesce(sum(i.total),0) as total_revenue,
    count(i.id) as invoice_count,
    coalesce(avg(i.total),0) as avg_invoice
  from invoices i
  where i.created_at >= :from and i.created_at < :to
""", nativeQuery = true)
    List<Object[]> kpiTotals(@Param("from") LocalDateTime from,
                             @Param("to") LocalDateTime to);


    @Query(value = """
  select ii.name as service_name, coalesce(sum(ii.line_total),0) as revenue
  from invoice_items ii
  join invoices i on i.id = ii.invoice_id
  where i.created_at >= :from and i.created_at < :to
    and ii.type = 'SERVICE'
  group by ii.name
  order by revenue desc
  limit 1
""", nativeQuery = true)
    List<Object[]> topService(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query(value = """
  select
    concat(e.name,' ',e.last_name) as employee_name,
    coalesce(sum(ii.line_total),0) as revenue
  from invoices i
  join reservations r on r.id = i.reservation_id
  join employees e on e.id = r.employee_id
  join invoice_items ii on ii.invoice_id = i.id
  where i.created_at >= :from and i.created_at < :to
    and ii.type = 'SERVICE'
  group by employee_name
  order by revenue desc
  limit 1
""", nativeQuery = true)
    List<Object[]> topEmployee(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query(value = """
  select i.payment_method as method, count(i.id) as cnt, coalesce(sum(i.total),0) as total
  from invoices i
  where i.created_at >= :from and i.created_at < :to
  group by i.payment_method
""", nativeQuery = true)
    List<Object[]> paymentBreakdown(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

}
