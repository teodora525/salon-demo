package demo.demo.repository;

import demo.demo.dto.ClientHistoryItemDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
public class ClientHistoryRepositoryImpl implements ClientHistoryRepository {

    private final EntityManager em;

    public ClientHistoryRepositoryImpl(EntityManager em) {
        this.em = em;
    }

    @Override
    public List<ClientHistoryItemDto> getHistory(
            Long clientId,
            LocalDateTime from,
            LocalDateTime to,
            String type
    ) {

        boolean includeServices = type == null || type.equalsIgnoreCase("ALL") || type.equalsIgnoreCase("SERVICE");
        boolean includeProducts = type == null || type.equalsIgnoreCase("ALL") || type.equalsIgnoreCase("PRODUCT");

        // Dinamički WHERE uslovi (Postgres ne voli :from IS NULL kada je parametar NULL bez tipa)
        String serviceWhere = "";
        if (from != null) serviceWhere += " AND r.start_time >= :from";
        if (to != null)   serviceWhere += " AND r.start_time <  :to";

        String productWhere = "";
        if (from != null) productWhere += " AND i.created_at >= :from";
        if (to != null)   productWhere += " AND i.created_at <  :to";

        List<String> parts = new ArrayList<>();

        if (includeServices) {
            parts.add("""
                SELECT
                  'SERVICE'                     AS type,
                  r.id                          AS reservation_id,
                  NULL                          AS invoice_id,
                  NULL                          AS ref_id,
                  s.name                        AS name,
                  1                             AS quantity,
                  s.price                       AS unit_price,
                  s.price                       AS line_total,
                  r.start_time                  AS date,
                  r.status                      AS status,
                  e.name                        AS employee_name,
                  e.last_name                   AS employee_last_name,
                  r.paid                        AS paid,
                  NULL                          AS payment_method
                FROM reservations r
                JOIN services s  ON s.id = r.service_id
                JOIN employees e ON e.id = r.employee_id
                WHERE r.client_id = :clientId
            """ + serviceWhere);
        }

        if (includeProducts) {
            parts.add("""
                SELECT
                  'PRODUCT'                     AS type,
                  r.id                          AS reservation_id,
                  i.id                          AS invoice_id,
                  it.ref_id                     AS ref_id,
                  it.name                       AS name,
                  it.quantity                   AS quantity,
                  it.unit_price                 AS unit_price,
                  it.line_total                 AS line_total,
                  i.created_at                  AS date,
                  r.status                      AS status,
                  e.name                        AS employee_name,
                  e.last_name                   AS employee_last_name,
                  r.paid                        AS paid,
                  i.payment_method              AS payment_method
                FROM reservations r
                JOIN invoices i       ON i.reservation_id = r.id
                JOIN invoice_items it ON it.invoice_id = i.id
                JOIN employees e      ON e.id = r.employee_id
                WHERE r.client_id = :clientId
            """ + productWhere);
        }

        if (parts.isEmpty()) return List.of();

        String sql = String.join("\nUNION ALL\n", parts) + "\nORDER BY date DESC";

        Query q = em.createNativeQuery(sql);
        q.setParameter("clientId", clientId);

        // setuj parametre samo ako postoje u query-ju
        if (from != null) q.setParameter("from", from);
        if (to != null)   q.setParameter("to", to);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = q.getResultList();

        return rows.stream().map(r -> new ClientHistoryItemDto(
                (String) r[0],
                r[1] == null ? null : ((Number) r[1]).longValue(),
                r[2] == null ? null : ((Number) r[2]).longValue(),
                r[3] == null ? null : ((Number) r[3]).longValue(),
                (String) r[4],
                r[5] == null ? null : ((Number) r[5]).intValue(),
                r[6] == null ? null : ((Number) r[6]).doubleValue(),
                r[7] == null ? null : ((Number) r[7]).doubleValue(),
                toLdt(r[8]),
                (String) r[9],
                (String) r[10],
                (String) r[11],
                (Boolean) r[12],
                (String) r[13]
        )).toList();
    }

    private LocalDateTime toLdt(Object v) {
        if (v == null) return null;
        if (v instanceof LocalDateTime ldt) return ldt;
        if (v instanceof Timestamp ts) return ts.toLocalDateTime();
        // fallback (retko, ali nekad)
        if (v instanceof java.util.Date d) return new Timestamp(d.getTime()).toLocalDateTime();
        throw new IllegalArgumentException("Unsupported datetime type: " + v.getClass());
    }
}
