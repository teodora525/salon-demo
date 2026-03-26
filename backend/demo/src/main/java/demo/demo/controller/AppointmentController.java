package demo.demo.controller;

import demo.demo.dto.AppointmentBookingRequest;
import demo.demo.dto.AppointmentResponse;
import demo.demo.dto.AppointmentUpdateRequest;
import demo.demo.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;

    @PostMapping
    public ResponseEntity<AppointmentResponse> book(@Valid @RequestBody AppointmentBookingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.bookAppointment(request));
    }

    @PutMapping("/{id}")
    public AppointmentResponse update(@PathVariable UUID id, @Valid @RequestBody AppointmentUpdateRequest request) {
        return appointmentService.updateAppointment(id, request);
    }

    @GetMapping("/{id}")
    public AppointmentResponse getById(@PathVariable UUID id) {
        return appointmentService.getAppointment(id);
    }

    @GetMapping
    public List<AppointmentResponse> getByDate(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return appointmentService.getAppointmentsByDate(date);
    }

    @GetMapping("/employee/{employeeId}")
    public List<AppointmentResponse> getByEmployeeAndDate(
            @PathVariable UUID employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return appointmentService.getAppointmentsByEmployeeAndDate(employeeId, date);
    }

    @GetMapping("/client/{clientId}/history")
    public List<AppointmentResponse> getClientHistory(@PathVariable UUID clientId) {
        return appointmentService.getClientHistory(clientId);
    }

    @PatchMapping("/{id}/adjust-duration")
    public AppointmentResponse adjustDuration(
            @PathVariable UUID id,
            @RequestParam int minutesDelta) {
        return appointmentService.adjustDuration(id, minutesDelta);
    }

    @PatchMapping("/{id}/complete-service")
    public AppointmentResponse completeService(@PathVariable UUID id) {
        return appointmentService.completeService(id);
    }

    @PatchMapping("/{id}/cancel")
    public AppointmentResponse cancel(@PathVariable UUID id) {
        return appointmentService.cancelAppointment(id);
    }

    @PatchMapping("/{id}/no-show")
    public AppointmentResponse noShow(@PathVariable UUID id) {
        return appointmentService.markNoShow(id);
    }

    @PatchMapping("/{id}/reassign")
    public AppointmentResponse reassign(
            @PathVariable UUID id,
            @RequestParam UUID employeeId,
            @RequestParam(required = false) String startTime) {
        return appointmentService.reassign(id, employeeId, startTime);
    }

    @PatchMapping("/{id}/reschedule")
    public AppointmentResponse reschedule(
            @PathVariable UUID id,
            @RequestParam String startTime) {
        return appointmentService.reschedule(id, startTime);
    }

    /**
     * Public SMS confirmation endpoint.
     * Called when the client clicks the link in their reminder SMS.
     * URL: GET /api/appointments/confirm/{token}
     */
    @GetMapping("/confirm/{token}")
    public ResponseEntity<Map<String, String>> confirmArrival(@PathVariable String token) {
        appointmentService.confirmArrival(token);
        return ResponseEntity.ok(Map.of(
                "status", "confirmed",
                "message", "Hvala! Vaš dolazak je potvrđen."
        ));
    }
}
