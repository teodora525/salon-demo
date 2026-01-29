package demo.demo.dto;

public class ServiceRevenueDto {

    private Long serviceId;
    private String serviceName;
    private Double totalRevenue;

    public ServiceRevenueDto(Long serviceId, String serviceName, Double totalRevenue) {
        this.serviceId = serviceId;
        this.serviceName = serviceName;
        this.totalRevenue = totalRevenue;
    }

    public Long getServiceId() { return serviceId; }
    public String getServiceName() { return serviceName; }
    public Double getTotalRevenue() { return totalRevenue; }
}
