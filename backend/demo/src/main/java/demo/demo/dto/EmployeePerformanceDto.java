package demo.demo.dto;

public class EmployeePerformanceDto {
    private Long employeeId;
    private String employeeName;
    private Long serviceCount;
    private Double revenue;

    public EmployeePerformanceDto(Long employeeId, String employeeName, Long serviceCount, Double revenue) {
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.serviceCount = serviceCount;
        this.revenue = revenue;
    }

    public Long getEmployeeId() { return employeeId; }
    public String getEmployeeName() { return employeeName; }
    public Long getServiceCount() { return serviceCount; }
    public Double getRevenue() { return revenue; }
}
