package demo.demo.dto;

public class EmployeePerformanceDto {

    private String employeeId;
    private String employeeName;
    private Long serviceCount;
    private Double revenue;

    public EmployeePerformanceDto(Object employeeId, String employeeName, Long serviceCount, Double revenue) {
        this.employeeId = employeeId == null ? null : employeeId.toString();
        this.employeeName = employeeName;
        this.serviceCount = serviceCount;
        this.revenue = revenue;
    }

    public String getEmployeeId() { return employeeId; }
    public String getEmployeeName() { return employeeName; }
    public Long getServiceCount() { return serviceCount; }
    public Double getRevenue() { return revenue; }
}
