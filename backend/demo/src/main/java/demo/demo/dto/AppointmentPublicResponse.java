package demo.demo.dto;

import demo.demo.domain.enums.AppointmentStatus;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class AppointmentPublicResponse {
    private String salonName;
    private String clientName;
    private String employeeName;
    private String serviceName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private int totalDurationMinutes;
    private AppointmentStatus status;
}
