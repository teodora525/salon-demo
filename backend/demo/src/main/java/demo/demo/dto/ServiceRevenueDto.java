package demo.demo.dto;

public class ServiceRevenueDto {

    private String serviceId;
    private String serviceName;
    private Double totalRevenue;

    public ServiceRevenueDto(Object serviceId, String serviceName, Double totalRevenue) {
        this.serviceId = serviceId == null ? null : serviceId.toString();
        this.serviceName = serviceName;
        this.totalRevenue = totalRevenue;
    }

    public String getServiceId() { return serviceId; }
    public String getServiceName() { return serviceName; }
    public Double getTotalRevenue() { return totalRevenue; }
}
