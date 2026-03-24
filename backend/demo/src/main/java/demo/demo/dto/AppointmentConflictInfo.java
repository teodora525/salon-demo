package demo.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class AppointmentConflictInfo {

    private UUID conflictingAppointmentId;
    private LocalDateTime conflictStart;
    private LocalDateTime conflictEnd;
    private String serviceName;
    private String clientName;
}
