package demo.demo.dto;

import demo.demo.domain.enums.AppointmentStatus;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
public class AppointmentResponse {

    private UUID id;
    private UUID clientId;
    private String clientName;
    private UUID employeeId;
    private String employeeName;
    private UUID serviceId;
    private String serviceName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private int baseDurationMinutes;
    private int adjustmentMinutes;
    private int totalDurationMinutes;
    private BigDecimal servicePriceAtBooking;
    private AppointmentStatus status;
    private String note;
    private boolean hasConflicts;
    private List<AppointmentConflictInfo> conflicts;
}
