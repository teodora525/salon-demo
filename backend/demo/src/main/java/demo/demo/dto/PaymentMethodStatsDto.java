package demo.demo.dto;

public class PaymentMethodStatsDto {
    private String method;   // CASH / CARD
    private Long count;      // broj računa
    private Double total;    // ukupno

    public PaymentMethodStatsDto(String method, Long count, Double total) {
        this.method = method;
        this.count = count;
        this.total = total;
    }

    public String getMethod() { return method; }
    public Long getCount() { return count; }
    public Double getTotal() { return total; }
}
