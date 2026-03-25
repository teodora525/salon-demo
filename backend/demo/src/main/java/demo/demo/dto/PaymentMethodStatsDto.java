package demo.demo.dto;

public class PaymentMethodStatsDto {

    private String method;
    private Long count;
    private Double total;

    public PaymentMethodStatsDto(String method, Long count, Double total) {
        this.method = method;
        this.count = count;
        this.total = total;
    }

    public String getMethod() { return method; }
    public Long getCount() { return count; }
    public Double getTotal() { return total; }
}
