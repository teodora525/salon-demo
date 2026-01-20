package demo.demo.dto;

import demo.demo.enums.ReservationStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class ReservationDto {
    public Long id;

    public Long clientId;
    public String clientName;
    public String clientPhone;

    public Long employeeId;
    public String employeeName;

    public Long serviceId;
    public String serviceName;
    public Integer serviceDuration;

    public LocalDateTime startTime;
    public LocalDateTime endTime;

    public ReservationStatus status;
    public String note;
    public Double servicePrice;
    public Boolean paid;


}
