package demo.demo.service;

import demo.demo.domain.Appointment;
import demo.demo.domain.Client;
import demo.demo.domain.Employee;
import demo.demo.domain.Salon;
import demo.demo.domain.Service;
import demo.demo.domain.enums.AppointmentStatus;
import demo.demo.dto.AppointmentBookingRequest;
import demo.demo.dto.AppointmentConflictInfo;
import demo.demo.dto.AppointmentPublicResponse;
import demo.demo.dto.AppointmentResponse;
import demo.demo.dto.AppointmentUpdateRequest;
import demo.demo.exception.BusinessRuleException;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.AppointmentRepository;
import demo.demo.repository.ClientRepository;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.SalonRepository;
import demo.demo.repository.ServiceRepository;
import demo.demo.security.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final EmployeeRepository employeeRepository;
    private final ClientRepository clientRepository;
    private final ServiceRepository serviceRepository;
    private final SalonRepository salonRepository;
    private final SchedulingService schedulingService;

    @Transactional
    public AppointmentResponse bookAppointment(AppointmentBookingRequest request) {
        UUID salonId = TenantContext.requireCurrentSalonId();

        Employee employee = employeeRepository.findByIdAndSalonId(request.getEmployeeId(), salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", request.getEmployeeId()));
        if (!employee.isActive()) {
            throw new BusinessRuleException("Employee is not active");
        }

        Client client = clientRepository.findByIdAndSalonId(request.getClientId(), salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Client", request.getClientId()));
        if (!client.isActive()) {
            throw new BusinessRuleException("Client is not active");
        }

        Service service = serviceRepository.findByIdAndSalonId(request.getServiceId(), salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Service", request.getServiceId()));
        if (!service.isActive()) {
            throw new BusinessRuleException("Service is not active");
        }

        schedulingService.validateShiftCoverage(employee.getId(), request.getStartTime());
        schedulingService.validateConcurrencyLimit(
                employee, request.getStartTime(), service.getBaseDurationMinutes());

        Appointment appointment = new Appointment();
        appointment.setSalonId(salonId);
        appointment.setClient(client);
        appointment.setEmployee(employee);
        appointment.setService(service);
        appointment.setStartTime(request.getStartTime());
        appointment.setBaseDurationMinutes(service.getBaseDurationMinutes());
        appointment.setServicePriceAtBooking(service.getPrice());
        appointment.setStatus(AppointmentStatus.SCHEDULED);
        appointment.setNote(request.getNote());

        Appointment saved = appointmentRepository.save(appointment);

        List<AppointmentConflictInfo> conflicts = schedulingService.detectConflicts(
                employee.getId(),
                saved.getStartTime(),
                saved.getTotalDuration());

        conflicts = conflicts.stream()
                .filter(c -> !c.getConflictingAppointmentId().equals(saved.getId()))
                .toList();

        return toResponse(saved, conflicts);
    }

    @Transactional(readOnly = true)
    public AppointmentResponse getAppointment(UUID id) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        Appointment appointment = appointmentRepository.findByIdAndSalonId(id, salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", id));

        List<AppointmentConflictInfo> conflicts = schedulingService.detectConflicts(
                appointment.getEmployee().getId(),
                appointment.getStartTime(),
                appointment.getTotalDuration());

        conflicts = conflicts.stream()
                .filter(c -> !c.getConflictingAppointmentId().equals(appointment.getId()))
                .toList();

        return toResponse(appointment, conflicts);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getAppointmentsByDate(LocalDate date) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();

        return appointmentRepository.findBySalonIdAndStartTimeBetweenEager(salonId, dayStart, dayEnd).stream()
                .map(appt -> toResponse(appt, Collections.emptyList()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getAppointmentsByEmployeeAndDate(UUID employeeId, LocalDate date) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();

        return appointmentRepository.findBySalonIdAndEmployeeIdAndStartTimeBetween(salonId, employeeId, dayStart, dayEnd).stream()
                .map(appt -> toResponse(appt, Collections.emptyList()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getClientHistory(UUID clientId) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        return appointmentRepository.findBySalonIdAndClientIdOrderByStartTimeDesc(salonId, clientId).stream()
                .map(appt -> toResponse(appt, Collections.emptyList()))
                .toList();
    }

    @Transactional
    public AppointmentResponse updateAppointment(UUID appointmentId, AppointmentUpdateRequest request) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        Appointment appointment = appointmentRepository.findByIdAndSalonId(appointmentId, salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));

        if (appointment.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new BusinessRuleException(
                    "Only SCHEDULED appointments can be updated. Current status: " + appointment.getStatus());
        }

        Employee employee = employeeRepository.findByIdAndSalonId(request.getEmployeeId(), salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", request.getEmployeeId()));
        if (!employee.isActive()) throw new BusinessRuleException("Employee is not active");

        Client client = clientRepository.findByIdAndSalonId(request.getClientId(), salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Client", request.getClientId()));
        if (!client.isActive()) throw new BusinessRuleException("Client is not active");

        Service service = serviceRepository.findByIdAndSalonId(request.getServiceId(), salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Service", request.getServiceId()));
        if (!service.isActive()) throw new BusinessRuleException("Service is not active");

        schedulingService.validateShiftCoverage(employee.getId(), request.getStartTime());

        appointment.setClient(client);
        appointment.setEmployee(employee);
        appointment.setService(service);
        appointment.setStartTime(request.getStartTime());
        appointment.setBaseDurationMinutes(service.getBaseDurationMinutes());
        appointment.setServicePriceAtBooking(service.getPrice());
        appointment.setNote(request.getNote());

        int requestedDuration = request.getDurationMinutes() > 0
                ? request.getDurationMinutes()
                : service.getBaseDurationMinutes();
        appointment.setAdjustmentMinutes(requestedDuration - service.getBaseDurationMinutes());

        Appointment saved = appointmentRepository.save(appointment);
        return toResponse(saved, Collections.emptyList());
    }

    @Transactional
    public AppointmentResponse adjustDuration(UUID appointmentId, int minutesDelta) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        Appointment appointment = appointmentRepository.findByIdAndSalonId(appointmentId, salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));

        if (appointment.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new BusinessRuleException(
                    "Duration can only be adjusted for SCHEDULED appointments");
        }

        appointment.adjustDuration(minutesDelta);

        if (appointment.getTotalDuration() <= 0) {
            throw new BusinessRuleException("Total duration must be positive");
        }

        Appointment saved = appointmentRepository.save(appointment);
        return toResponse(saved, Collections.emptyList());
    }

    @Transactional
    public AppointmentResponse completeService(UUID appointmentId) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        Appointment appointment = appointmentRepository.findByIdAndSalonId(appointmentId, salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));

        if (appointment.getStatus() != AppointmentStatus.SCHEDULED
                && appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new BusinessRuleException(
                    "Only SCHEDULED or CONFIRMED appointments can transition to PENDING_PAYMENT. Current status: "
                            + appointment.getStatus());
        }

        appointment.setStatus(AppointmentStatus.PENDING_PAYMENT);
        Appointment saved = appointmentRepository.save(appointment);
        return toResponse(saved, Collections.emptyList());
    }

    @Transactional
    public AppointmentResponse cancelAppointment(UUID appointmentId) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        Appointment appointment = appointmentRepository.findByIdAndSalonId(appointmentId, salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));

        if (appointment.getStatus() == AppointmentStatus.COMPLETED
                || appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BusinessRuleException(
                    "Cannot cancel an appointment with status: " + appointment.getStatus());
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);
        Appointment saved = appointmentRepository.save(appointment);
        return toResponse(saved, Collections.emptyList());
    }

    @Transactional
    public AppointmentResponse markNoShow(UUID appointmentId) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        Appointment appointment = appointmentRepository.findByIdAndSalonId(appointmentId, salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));

        if (appointment.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new BusinessRuleException(
                    "Only SCHEDULED appointments can be marked as NO_SHOW. Current status: "
                            + appointment.getStatus());
        }

        appointment.setStatus(AppointmentStatus.NO_SHOW);
        Appointment saved = appointmentRepository.save(appointment);
        return toResponse(saved, Collections.emptyList());
    }

    @Transactional
    public AppointmentResponse reassign(UUID appointmentId, UUID newEmployeeId, String newStartTimeIso) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        Appointment appointment = appointmentRepository.findByIdAndSalonId(appointmentId, salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));

        if (appointment.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new BusinessRuleException(
                    "Only SCHEDULED appointments can be reassigned. Current status: " + appointment.getStatus());
        }

        Employee newEmployee = employeeRepository.findByIdAndSalonId(newEmployeeId, salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", newEmployeeId));

        if (!newEmployee.isActive()) {
            throw new BusinessRuleException("Target employee is not active");
        }

        LocalDateTime startTime = (newStartTimeIso != null && !newStartTimeIso.isBlank())
                ? LocalDateTime.parse(newStartTimeIso)
                : appointment.getStartTime();

        schedulingService.validateShiftCoverage(newEmployee.getId(), startTime);
        schedulingService.validateConcurrencyLimit(newEmployee, startTime, appointment.getTotalDuration());

        appointment.setEmployee(newEmployee);
        appointment.setStartTime(startTime);

        Appointment saved = appointmentRepository.save(appointment);
        return toResponse(saved, Collections.emptyList());
    }

    @Transactional
    public AppointmentResponse reschedule(UUID appointmentId, String newStartTimeIso) {
        UUID salonId = TenantContext.requireCurrentSalonId();
        Appointment appointment = appointmentRepository.findByIdAndSalonId(appointmentId, salonId)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", appointmentId));

        if (appointment.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new BusinessRuleException(
                    "Only SCHEDULED appointments can be rescheduled. Current status: " + appointment.getStatus());
        }

        LocalDateTime newStartTime = LocalDateTime.parse(newStartTimeIso);
        schedulingService.validateShiftCoverage(appointment.getEmployee().getId(), newStartTime);

        appointment.setStartTime(newStartTime);
        Appointment saved = appointmentRepository.save(appointment);
        return toResponse(saved, Collections.emptyList());
    }

    // ── Public SMS token actions (no auth — resolved by unique token) ──

    @Transactional
    public AppointmentPublicResponse confirmArrival(String token) {
        Appointment appointment = appointmentRepository.findByUniqueConfirmToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", "token=" + token));

        if (appointment.getStatus() != AppointmentStatus.SCHEDULED
                && appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new BusinessRuleException(
                    "Termin ne može biti potvrđen jer ima status: " + appointment.getStatus());
        }

        appointment.setStatus(AppointmentStatus.CONFIRMED);
        Appointment saved = appointmentRepository.save(appointment);
        return toPublicResponse(saved);
    }

    @Transactional(readOnly = true)
    public AppointmentPublicResponse getAppointmentByToken(String token) {
        Appointment appointment = appointmentRepository.findByUniqueConfirmToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", "token=" + token));
        return toPublicResponse(appointment);
    }

    @Transactional
    public AppointmentPublicResponse cancelByToken(String token) {
        Appointment appointment = appointmentRepository.findByUniqueConfirmToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", "token=" + token));

        if (appointment.getStatus() == AppointmentStatus.COMPLETED
                || appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new BusinessRuleException(
                    "Termin ne može biti otkazan jer ima status: " + appointment.getStatus());
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);
        Appointment saved = appointmentRepository.save(appointment);
        return toPublicResponse(saved);
    }

    private AppointmentPublicResponse toPublicResponse(Appointment appt) {
        String salonName = salonRepository.findById(appt.getSalonId())
                .map(Salon::getName)
                .orElse("Salon");
        AppointmentPublicResponse r = new AppointmentPublicResponse();
        r.setSalonName(salonName);
        r.setClientName(appt.getClient().getFirstName() + " " + appt.getClient().getLastName());
        r.setEmployeeName(appt.getEmployee().getFullName());
        r.setServiceName(appt.getService().getName());
        r.setStartTime(appt.getStartTime());
        r.setEndTime(appt.calculateEndTime());
        r.setTotalDurationMinutes(appt.getTotalDuration());
        r.setStatus(appt.getStatus());
        return r;
    }

    private AppointmentResponse toResponse(Appointment appt, List<AppointmentConflictInfo> conflicts) {
        AppointmentResponse response = new AppointmentResponse();
        response.setId(appt.getId());
        response.setClientId(appt.getClient().getId());
        response.setClientName(appt.getClient().getFirstName() + " " + appt.getClient().getLastName());
        response.setEmployeeId(appt.getEmployee().getId());
        response.setEmployeeName(appt.getEmployee().getFullName());
        response.setServiceId(appt.getService().getId());
        response.setServiceName(appt.getService().getName());
        response.setStartTime(appt.getStartTime());
        response.setEndTime(appt.calculateEndTime());
        response.setBaseDurationMinutes(appt.getBaseDurationMinutes());
        response.setAdjustmentMinutes(appt.getAdjustmentMinutes());
        response.setTotalDurationMinutes(appt.getTotalDuration());
        response.setServicePriceAtBooking(appt.getServicePriceAtBooking());
        response.setStatus(appt.getStatus());
        response.setNote(appt.getNote());
        response.setHasConflicts(!conflicts.isEmpty());
        response.setConflicts(conflicts);
        return response;
    }
}
