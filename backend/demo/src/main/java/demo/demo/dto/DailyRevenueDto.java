package demo.demo.dto;

import java.sql.Date;
import java.time.LocalDate;

public class DailyRevenueDto {

    private LocalDate date;
    private Double total;

    // Hibernate često vrati LocalDate + BigDecimal
    public DailyRevenueDto(LocalDate date, Number total) {
        this.date = date;
        this.total = (total == null) ? 0.0 : total.doubleValue();
    }

    // Nekad vrati java.sql.Date (zavisi od DB/dijalekta)
    public DailyRevenueDto(Date date, Number total) {
        this.date = (date == null) ? null : date.toLocalDate();
        this.total = (total == null) ? 0.0 : total.doubleValue();
    }

    public LocalDate getDate() { return date; }
    public Double getTotal() { return total; }
}
