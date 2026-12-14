package demo.demo.repository;

import demo.demo.domain.InvoiceLineItem;
import demo.demo.domain.enums.LineItemType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface InvoiceLineItemRepository extends JpaRepository<InvoiceLineItem, UUID> {

    @Query("SELECT li FROM InvoiceLineItem li " +
            "JOIN FETCH li.invoice inv " +
            "JOIN FETCH inv.appointment a " +
            "JOIN FETCH a.employee " +
            "WHERE li.salonId = :salonId AND a.client.id = :clientId AND li.itemType = :itemType " +
            "ORDER BY inv.invoiceDate DESC")
    List<InvoiceLineItem> findBySalonIdAndClientIdAndItemType(
            @Param("salonId") UUID salonId,
            @Param("clientId") UUID clientId,
            @Param("itemType") LineItemType itemType);
}
