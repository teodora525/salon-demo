package demo.demo.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
public class AppointmentUpdateRequest {

    @NotNull(message = "Client ID is required")
    private UUID clientId;

    @NotNull(message = "Employee ID is required")
    private UUID employeeId;

    @NotNull(message = "Service ID is required")
    private UUID serviceId;

    @NotNull(message = "Start time is required")
    private LocalDateTime startTime;

    private int durationMinutes;

    private String note;
}
