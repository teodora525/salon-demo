package demo.demo.service;

import demo.demo.domain.Client;
import demo.demo.domain.Employee;
import demo.demo.domain.Reservation;
import demo.demo.domain.Service;
import demo.demo.domain.WorkingHours;
import demo.demo.dto.ReservationDto;
import demo.demo.dto.SalonHoursDto;
import demo.demo.enums.ReservationStatus;
import demo.demo.enums.ShiftType;
import demo.demo.repository.ClientRepository;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.ReservationRepository;
import demo.demo.repository.ServiceRepository;
import demo.demo.repository.WorkingHoursRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@org.springframework.stereotype.Service
public class ReservationService {

    private final ReservationRepository reservationRepo;
    private final ClientRepository clientRepo;
    private final EmployeeRepository employeeRepo;
    private final ServiceRepository serviceRepo;
    private final SalonHoursService salonHoursService;
    private final ShiftOverrideService shiftOverrideService;

    public ReservationService(ReservationRepository reservationRepo,
                              ClientRepository clientRepo,
                              EmployeeRepository employeeRepo,
                              ServiceRepository serviceRepo,
                              SalonHoursService salonHoursService, ShiftOverrideService shiftOverrideService) {
        this.reservationRepo = reservationRepo;
        this.clientRepo = clientRepo;
        this.employeeRepo = employeeRepo;
        this.serviceRepo = serviceRepo;
        this.salonHoursService = salonHoursService;
        this.shiftOverrideService = shiftOverrideService;
    }

    // ======== DTO API (Controller koristi ove metode) ========

    public List<ReservationDto> findForDay(LocalDate date) {
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();

        return reservationRepo.findForDay(dayStart, dayEnd)
                .stream()
                .map(this::toDto)
                .toList();
    }

    public ReservationDto findDtoById(Long id) {
        Reservation r = reservationRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Reservation not found: " + id));
        return toDto(r);
    }

    public ReservationDto createFromDto(ReservationDto dto) {
        // obavezna polja
        if (dto.getClientId() == null) throw new RuntimeException("clientId is required");
        if (dto.getEmployeeId() == null) throw new RuntimeException("employeeId is required");
        if (dto.getServiceId() == null) throw new RuntimeException("serviceId is required");
        if (dto.getStartTime() == null) throw new RuntimeException("startTime is required");

        Client client = clientRepo.findById(dto.getClientId())
                .orElseThrow(() -> new RuntimeException("Client not found"));
        Employee employee = employeeRepo.findById(dto.getEmployeeId())
                .orElseThrow(() -> new RuntimeException("Employee not found"));
        Service service = serviceRepo.findById(dto.getServiceId())
                .orElseThrow(() -> new RuntimeException("Service not found"));

        Reservation r = new Reservation();
        r.setClient(client);
        r.setEmployee(employee);
        r.setService(service);

        r.setStartTime(dto.getStartTime());

        // endTime: ako nije poslat -> start + trajanje usluge
        if (dto.getEndTime() != null) {
            r.setEndTime(dto.getEndTime());
        } else {
            r.setEndTime(dto.getStartTime().plusMinutes(service.getDuration()));
        }

        // status default
        ReservationStatus status = dto.getStatus() != null ? dto.getStatus() : ReservationStatus.SCHEDULED;
        r.setStatus(status);

        r.setNote(dto.getNote());
        r.setSmsReminderSent(false);

        validateReservation(r, null); // null = create

        Reservation saved = reservationRepo.save(r);
        return toDto(saved);
    }

    public ReservationDto updateFromDto(Long id, ReservationDto dto) {
        Reservation existing = reservationRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Reservation not found: " + id));

        // update relacije (ako stižu)
        if (dto.getClientId() != null) {
            Client client = clientRepo.findById(dto.getClientId())
                    .orElseThrow(() -> new RuntimeException("Client not found"));
            existing.setClient(client);
        }

        if (dto.getEmployeeId() != null) {
            Employee employee = employeeRepo.findById(dto.getEmployeeId())
                    .orElseThrow(() -> new RuntimeException("Employee not found"));
            existing.setEmployee(employee);
        }

        if (dto.getServiceId() != null) {
            Service service = serviceRepo.findById(dto.getServiceId())
                    .orElseThrow(() -> new RuntimeException("Service not found"));
            existing.setService(service);
        }

        // vremena
        if (dto.getStartTime() != null) existing.setStartTime(dto.getStartTime());
        if (dto.getEndTime() != null) existing.setEndTime(dto.getEndTime());

        // ako endTime nije poslat, a imamo start + service -> popuni
        if (existing.getEndTime() == null && existing.getStartTime() != null && existing.getService() != null) {
            existing.setEndTime(existing.getStartTime().plusMinutes(existing.getService().getDuration()));
        }

        // status/note
        if (dto.getStatus() != null) existing.setStatus(dto.getStatus());
        existing.setNote(dto.getNote());

        // ako je cancelovan, ne mora overlap/hours (opciono), ali ja bih i dalje držao ispravna vremena
        validateReservation(existing, existing.getId());

        Reservation saved = reservationRepo.save(existing);
        return toDto(saved);
    }

    public void delete(Long id) {
        reservationRepo.deleteById(id);
    }


    private void validateReservation(Reservation r, Long excludeId) {
        if (r.getClient() == null) throw new RuntimeException("Client is required");
        if (r.getEmployee() == null) throw new RuntimeException("Employee is required");
        if (r.getService() == null) throw new RuntimeException("Service is required");
        if (r.getStartTime() == null) throw new RuntimeException("StartTime is required");
        if (r.getEndTime() == null) throw new RuntimeException("EndTime is required");

        if (!r.getEndTime().isAfter(r.getStartTime())) {
            throw new RuntimeException("EndTime must be after StartTime");
        }

        // isti dan (board je dnevni)
        if (!r.getStartTime().toLocalDate().equals(r.getEndTime().toLocalDate())) {
            throw new RuntimeException("Reservation must be within the same day.");
        }

        // ako je CANCELLED, možeš preskočiti overlap validaciju (praktično)
        if (r.getStatus() == ReservationStatus.CANCELED) { // ili CANCELLED (uskladi sa enumom)
            return;
        }

        ensureWithinSalonHours(r.getStartTime(), r.getEndTime());
        ensureWithinEmployeeShift(r.getEmployee(), r.getStartTime(), r.getEndTime());


        // overlap
        boolean overlap;
        if (excludeId == null) {
            overlap = reservationRepo.existsOverlapping(
                    r.getEmployee(),
                    r.getStartTime(),
                    r.getEndTime(),
                    ReservationStatus.CANCELED
            );
        } else {
            overlap = reservationRepo.existsOverlappingExcludingId(
                    r.getEmployee(),
                    excludeId,
                    r.getStartTime(),
                    r.getEndTime(),
                    ReservationStatus.CANCELED
            );
        }

        if (overlap) {
            throw new RuntimeException("Employee already has reservation in that time slot.");
        }
    }


    private void ensureWithinSalonHours(LocalDateTime start, LocalDateTime end) {
        LocalDate date = start.toLocalDate();
        SalonHoursDto hours = salonHoursService.getHoursForDate(date);

        if (!hours.isOpen()) {
            throw new RuntimeException("Salon is closed for selected date.");
        }

        if (hours.getStartTime() == null || hours.getEndTime() == null) {
            throw new RuntimeException("Salon working hours not configured for selected date.");
        }

        LocalTime st = start.toLocalTime();
        LocalTime en = end.toLocalTime();

        if (st.isBefore(hours.getStartTime()) || en.isAfter(hours.getEndTime())) {
            throw new RuntimeException("Reservation is outside salon working hours.");
        }
    }

    private ReservationDto toDto(Reservation r) {
        ReservationDto dto = new ReservationDto();
        dto.setId(r.getId());

        dto.setClientId(r.getClient().getId());
        dto.setClientName(r.getClient().getName() + " " + r.getClient().getLastName());
        dto.setClientPhone(r.getClient().getPhoneNumber());

        dto.setEmployeeId(r.getEmployee().getId());
        dto.setEmployeeName(r.getEmployee().getName() + " " + r.getEmployee().getLastName());

        dto.setServiceId(r.getService().getId());
        dto.setServiceName(r.getService().getName());
        dto.setServiceDuration(r.getService().getDuration());

        dto.setStartTime(r.getStartTime());
        dto.setEndTime(r.getEndTime());

        dto.setStatus(r.getStatus());
        dto.setNote(r.getNote());

        return dto;
    }
    private void ensureWithinEmployeeShift(Employee employee, LocalDateTime start, LocalDateTime end) {
        LocalDate date = start.toLocalDate();

        // override > weekly template
        ShiftType shift = shiftOverrideService.getEffectiveShift(employee.getId(), date);

        if (shift == ShiftType.OFF) {
            throw new RuntimeException("Employee does not work on selected date.");
        }

        LocalTime shiftStart = (shift == ShiftType.FIRST) ? LocalTime.of(8, 0) : LocalTime.of(14, 0);
        LocalTime shiftEnd   = (shift == ShiftType.FIRST) ? LocalTime.of(14, 0) : LocalTime.of(20, 0);

        LocalTime st = start.toLocalTime();
        LocalTime en = end.toLocalTime();

        if (st.isBefore(shiftStart) || en.isAfter(shiftEnd)) {
            throw new RuntimeException("Reservation is outside employee shift.");
        }
    }


}
