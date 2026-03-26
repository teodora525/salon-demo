package demo.demo.dto;

public class MonthlyRevenueDto {

    private Integer year;
    private Integer month;
    private Double total;

    public MonthlyRevenueDto(Integer year, Integer month, Double total) {
        this.year = year;
        this.month = month;
        this.total = total;
    }

    public Integer getYear() { return year; }
    public Integer getMonth() { return month; }
    public Double getTotal() { return total; }
}
