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

    Optional<Invoice> findByAppointmentId(UUID appointmentId);

    List<Invoice> findByInvoiceDateBetween(LocalDateTime from, LocalDateTime to);

    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    @Query("SELECT a.employee.id, a.employee.firstName, a.employee.lastName, " +
            "SUM(i.totalAmount), COUNT(i.id) " +
            "FROM Invoice i JOIN i.appointment a " +
            "WHERE i.invoiceDate >= :from AND i.invoiceDate < :to " +
            "GROUP BY a.employee.id, a.employee.firstName, a.employee.lastName " +
            "ORDER BY SUM(i.totalAmount) DESC")
    List<Object[]> findRevenueByEmployee(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("SELECT a.service.code, a.service.name, COUNT(a.id), SUM(i.totalAmount) " +
            "FROM Invoice i JOIN i.appointment a " +
            "WHERE i.invoiceDate >= :from AND i.invoiceDate < :to " +
            "GROUP BY a.service.id, a.service.code, a.service.name " +
            "ORDER BY COUNT(a.id) DESC")
    List<Object[]> findRevenueByService(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);
}
