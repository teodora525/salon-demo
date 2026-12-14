package demo.demo.repository;

import demo.demo.domain.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    Optional<Invoice> findBySalonIdAndAppointmentId(UUID salonId, UUID appointmentId);

    List<Invoice> findBySalonIdAndInvoiceDateBetween(UUID salonId, LocalDateTime from, LocalDateTime to);

    Optional<Invoice> findBySalonIdAndInvoiceNumber(UUID salonId, String invoiceNumber);

    @Query("SELECT a.employee.id, a.employee.firstName, a.employee.lastName, " +
            "SUM(i.totalAmount), COUNT(i.id) " +
            "FROM Invoice i JOIN i.appointment a " +
            "WHERE i.salonId = :salonId AND i.invoiceDate >= :from AND i.invoiceDate < :to " +
            "GROUP BY a.employee.id, a.employee.firstName, a.employee.lastName " +
            "ORDER BY SUM(i.totalAmount) DESC")
    List<Object[]> findRevenueByEmployee(
            @Param("salonId") UUID salonId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("SELECT a.service.code, a.service.name, COUNT(a.id), SUM(i.totalAmount) " +
            "FROM Invoice i JOIN i.appointment a " +
            "WHERE i.salonId = :salonId AND i.invoiceDate >= :from AND i.invoiceDate < :to " +
            "GROUP BY a.service.id, a.service.code, a.service.name " +
            "ORDER BY COUNT(a.id) DESC")
    List<Object[]> findRevenueByService(
            @Param("salonId") UUID salonId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    // ====== Report queries (tenant-scoped) ======

    @Query(value = """
        SELECT CAST(i.invoice_date AS date) AS day,
               COALESCE(SUM(i.total_amount), 0) AS total
        FROM invoices i
        WHERE i.salon_id = :salonId
          AND i.invoice_date >= :from AND i.invoice_date < :to
        GROUP BY day
        ORDER BY day
    """, nativeQuery = true)
    List<Object[]> dailyRevenueNative(@Param("salonId") UUID salonId,
                                      @Param("from") LocalDateTime from,
                                      @Param("to") LocalDateTime to);

    @Query(value = """
        SELECT EXTRACT(YEAR FROM i.invoice_date) AS y,
               EXTRACT(MONTH FROM i.invoice_date) AS m,
               COALESCE(SUM(i.total_amount), 0) AS total
        FROM invoices i
        WHERE i.salon_id = :salonId
          AND i.invoice_date >= :from AND i.invoice_date < :to
        GROUP BY y, m
        ORDER BY y, m
    """, nativeQuery = true)
    List<Object[]> monthlyRevenueNative(@Param("salonId") UUID salonId,
                                        @Param("from") LocalDateTime from,
                                        @Param("to") LocalDateTime to);

    @Query(value = """
        SELECT e.id AS employee_id,
               CONCAT(e.first_name, ' ', e.last_name) AS employee_name,
               COUNT(i.id) AS cnt,
               COALESCE(SUM(i.total_amount), 0) AS revenue
        FROM invoices i
        JOIN appointments a ON a.id = i.appointment_id
        JOIN employees e ON e.id = a.employee_id
        WHERE i.salon_id = :salonId
          AND i.invoice_date >= :from AND i.invoice_date < :to
        GROUP BY e.id, employee_name
        ORDER BY revenue DESC
    """, nativeQuery = true)
    List<Object[]> employeePerformanceNative(@Param("salonId") UUID salonId,
                                             @Param("from") LocalDateTime from,
                                             @Param("to") LocalDateTime to);

    @Query(value = """
        SELECT i.payment_method AS method,
               COUNT(i.id) AS cnt,
               COALESCE(SUM(i.total_amount), 0) AS total
        FROM invoices i
        WHERE i.salon_id = :salonId
          AND i.invoice_date >= :from AND i.invoice_date < :to
        GROUP BY i.payment_method
        ORDER BY total DESC
    """, nativeQuery = true)
    List<Object[]> paymentMethodStatsNative(@Param("salonId") UUID salonId,
                                            @Param("from") LocalDateTime from,
                                            @Param("to") LocalDateTime to);

    @Query(value = """
        SELECT COALESCE(SUM(i.total_amount), 0) AS total_revenue,
               COUNT(i.id) AS invoice_count,
               COALESCE(AVG(i.total_amount), 0) AS avg_invoice
        FROM invoices i
        WHERE i.salon_id = :salonId
          AND i.invoice_date >= :from AND i.invoice_date < :to
    """, nativeQuery = true)
    List<Object[]> kpiTotals(@Param("salonId") UUID salonId,
                             @Param("from") LocalDateTime from,
                             @Param("to") LocalDateTime to);

    @Query(value = """
        SELECT ili.item_name AS service_name,
               COALESCE(SUM(ili.subtotal), 0) AS revenue
        FROM invoice_line_items ili
        JOIN invoices i ON i.id = ili.invoice_id
        WHERE i.salon_id = :salonId
          AND i.invoice_date >= :from AND i.invoice_date < :to
          AND ili.item_type = 'SERVICE'
        GROUP BY ili.item_name
        ORDER BY revenue DESC
        LIMIT 1
    """, nativeQuery = true)
    List<Object[]> topService(@Param("salonId") UUID salonId,
                              @Param("from") LocalDateTime from,
                              @Param("to") LocalDateTime to);

    @Query(value = """
        SELECT CONCAT(e.first_name, ' ', e.last_name) AS employee_name,
               COALESCE(SUM(i.total_amount), 0) AS revenue
        FROM invoices i
        JOIN appointments a ON a.id = i.appointment_id
        JOIN employees e ON e.id = a.employee_id
        WHERE i.salon_id = :salonId
          AND i.invoice_date >= :from AND i.invoice_date < :to
        GROUP BY e.id, employee_name
        ORDER BY revenue DESC
        LIMIT 1
    """, nativeQuery = true)
    List<Object[]> topEmployee(@Param("salonId") UUID salonId,
                               @Param("from") LocalDateTime from,
                               @Param("to") LocalDateTime to);

    @Query(value = """
        SELECT i.payment_method AS method,
               COUNT(i.id) AS cnt,
               COALESCE(SUM(i.total_amount), 0) AS total
        FROM invoices i
        WHERE i.salon_id = :salonId
          AND i.invoice_date >= :from AND i.invoice_date < :to
        GROUP BY i.payment_method
    """, nativeQuery = true)
    List<Object[]> paymentBreakdown(@Param("salonId") UUID salonId,
                                    @Param("from") LocalDateTime from,
                                    @Param("to") LocalDateTime to);
}
