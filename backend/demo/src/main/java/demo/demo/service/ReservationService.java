package demo.demo.service;

import demo.demo.domain.Client;
import demo.demo.domain.Employee;
import demo.demo.domain.Reservation;
import demo.demo.domain.Service;
import demo.demo.dto.ReservationDto;
import demo.demo.dto.ShiftRangeDto;
import demo.demo.dto.TimeSlotDto;
import demo.demo.enums.ReservationStatus;
import demo.demo.enums.ShiftType;
import demo.demo.repository.ClientRepository;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.ReservationRepository;
import demo.demo.repository.ServiceRepository;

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

    private final ShiftOverrideService shiftOverrideService;

    // (SALON HOURS) Ako koristiš salon hours, ostavi ova 2 reda:
    private final SalonHoursService salonHoursService;

    public ReservationService(ReservationRepository reservationRepo,
                              ClientRepository clientRepo,
                              EmployeeRepository employeeRepo,
                              ServiceRepository serviceRepo,
                              SalonHoursService salonHoursService, // (SALON HOURS)
                              ShiftOverrideService shiftOverrideService) {
        this.reservationRepo = reservationRepo;
        this.clientRepo = clientRepo;
        this.employeeRepo = employeeRepo;
        this.serviceRepo = serviceRepo;
        this.salonHoursService = salonHoursService; // (SALON HOURS)
        this.shiftOverrideService = shiftOverrideService;
    }

    // ======== DTO API ========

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
        ReservationStatus status = (dto.getStatus() != null) ? dto.getStatus() : ReservationStatus.SCHEDULED;
        r.setStatus(status);

        r.setNote(dto.getNote());
        r.setSmsReminderSent(false);

        // VALIDACIJE (bez overlap provere)
        validateBasics(r.getStartTime(), r.getEndTime());
        // (SALON HOURS)
        ensureWithinSalonHours(r.getStartTime(), r.getEndTime());
        ensureWithinEmployeeShift(employee, r.getStartTime(), r.getEndTime());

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

        // Ako je otkazan, i dalje držimo normalna vremena (ali možeš preskočiti salon/shift ako želiš)
        if (existing.getStatus() != ReservationStatus.CANCELED) {
            validateBasics(existing.getStartTime(), existing.getEndTime());
            // (SALON HOURS)
            ensureWithinSalonHours(existing.getStartTime(), existing.getEndTime());
            ensureWithinEmployeeShift(existing.getEmployee(), existing.getStartTime(), existing.getEndTime());
        } else {
            // bar osnovna provera vremena
            validateBasics(existing.getStartTime(), existing.getEndTime());
        }

        Reservation saved = reservationRepo.save(existing);
        return toDto(saved);
    }

    public void delete(Long id) {
        reservationRepo.deleteById(id);
    }

    // ======== VALIDACIJE ========

    private void validateBasics(LocalDateTime start, LocalDateTime end) {
        if (start == null) throw new RuntimeException("StartTime is required");
        if (end == null) throw new RuntimeException("EndTime is required");

        if (!end.isAfter(start)) {
            throw new RuntimeException("EndTime must be after StartTime");
        }

        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw new RuntimeException("Reservation must be within the same day.");
        }
    }

    // (SALON HOURS) - izbriši ceo metod ako ne koristiš salonHoursService
    private void ensureWithinSalonHours(LocalDateTime start, LocalDateTime end) {
        LocalDate date = start.toLocalDate();
        var hours = salonHoursService.getHoursForDate(date);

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

    // ======== TO DTO ========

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


    // ovo su heleperi za time slot
    public List<TimeSlotDto> getEmployeeSlots(Long employeeId, Long serviceId, LocalDate date, int stepMinutes) {
        if (employeeId == null) throw new RuntimeException("employeeId is required");
        if (serviceId == null) throw new RuntimeException("serviceId is required");
        if (date == null) throw new RuntimeException("date is required");
        if (stepMinutes <= 0) stepMinutes = 30;

        Employee employee = employeeRepo.findById(employeeId)
                .orElseThrow(() -> new RuntimeException("Employee not found"));
        Service service = serviceRepo.findById(serviceId)
                .orElseThrow(() -> new RuntimeException("Service not found"));

        // 1) shift range
        ShiftRange range = getEmployeeShiftRange(employeeId, date); // baca ako OFF
        LocalDateTime shiftStart = LocalDateTime.of(date, range.start);
        LocalDateTime shiftEnd = LocalDateTime.of(date, range.end);

        // 2) učitaj sve rezervacije tog radnika za dan (jedan upit)
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();
        List<Reservation> reservations = reservationRepo.findForEmployeeDay(
                employeeId, dayStart, dayEnd, ReservationStatus.CANCELED
        );

        // 3) generiši slotove (start ide u koracima stepMinutes)
        int duration = service.getDuration();
        List<TimeSlotDto> slots = new java.util.ArrayList<>();

        LocalDateTime cursor = shiftStart;
        while (!cursor.plusMinutes(duration).isAfter(shiftEnd)) {
            LocalDateTime slotStart = cursor;
            LocalDateTime slotEnd = cursor.plusMinutes(duration);

            ensureWithinSalonHours(slotStart, slotEnd); // ako želiš striktno

            // koliko se preklapa sa postojećim rezervacijama
            int overlapCount = countOverlap(reservations, slotStart, slotEnd);

            slots.add(new TimeSlotDto(slotStart, slotEnd, overlapCount));

            cursor = cursor.plusMinutes(stepMinutes);
        }

        return slots;
    }

    public ShiftRangeDto getEmployeeWorkingRange(Long employeeId, LocalDate date) {
        if (employeeId == null) throw new RuntimeException("employeeId is required");
        if (date == null) throw new RuntimeException("date is required");

        ShiftRange range = getEmployeeShiftRange(employeeId, date);
        ShiftRangeDto dto = new ShiftRangeDto();
        dto.setDate(date);
        dto.setStart(range.start);
        dto.setEnd(range.end);
        return dto;
    }

// ===== helperi =====

    private int countOverlap(List<Reservation> reservations, LocalDateTime start, LocalDateTime end) {
        int cnt = 0;
        for (Reservation r : reservations) {
            // overlap: start < r.end && end > r.start
            if (start.isBefore(r.getEndTime()) && end.isAfter(r.getStartTime())) {
                cnt++;
            }
        }
        return cnt;
    }

    private ShiftRange getEmployeeShiftRange(Long employeeId, LocalDate date) {
        ShiftType shift = shiftOverrideService.getEffectiveShift(employeeId, date);

        if (shift == ShiftType.OFF) {
            throw new RuntimeException("Employee does not work on selected date.");
        }

        LocalTime start = (shift == ShiftType.FIRST) ? LocalTime.of(8, 0) : LocalTime.of(14, 0);
        LocalTime end   = (shift == ShiftType.FIRST) ? LocalTime.of(14, 0) : LocalTime.of(20, 0);

        return new ShiftRange(start, end);
    }

    private static class ShiftRange {
        final LocalTime start;
        final LocalTime end;
        ShiftRange(LocalTime start, LocalTime end) {
            this.start = start;
            this.end = end;
        }
    }
}
