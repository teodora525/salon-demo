package demo.demo.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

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
import demo.demo.repository.EmployeeVacationRepository;
import demo.demo.repository.ReservationRepository;
import demo.demo.repository.ServiceRepository;

@org.springframework.stereotype.Service
public class ReservationService {

    private final ReservationRepository reservationRepo;
    private final ClientRepository clientRepo;
    private final EmployeeRepository employeeRepo;
    private final ServiceRepository serviceRepo;

    private final ShiftOverrideService shiftOverrideService;
    private final EmployeeVacationRepository vacationRepo;

    // (SALON HOURS) Ako koristiš salon hours, ostavi ova 2 reda:
    private final SalonHoursService salonHoursService;

    public ReservationService(ReservationRepository reservationRepo,
                              ClientRepository clientRepo,
                              EmployeeRepository employeeRepo,
                              ServiceRepository serviceRepo,
                              SalonHoursService salonHoursService, // (SALON HOURS)
                              ShiftOverrideService shiftOverrideService,
                              EmployeeVacationRepository vacationRepo) {
        this.reservationRepo = reservationRepo;
        this.clientRepo = clientRepo;
        this.employeeRepo = employeeRepo;
        this.serviceRepo = serviceRepo;
        this.salonHoursService = salonHoursService; // (SALON HOURS)
        this.shiftOverrideService = shiftOverrideService;
        this.vacationRepo = vacationRepo;
    }

    // ======== DTO API ========

    public List<ReservationDto> findForDay(LocalDate date) {
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();

        return reservationRepo.findForDay(dayStart, dayEnd, ReservationStatus.CANCELED)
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
        if (dto.getClientId() == null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "clientId is required");
        if (dto.getEmployeeId() == null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "employeeId is required");
        if (dto.getServiceId() == null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "serviceId is required");
        if (dto.getStartTime() == null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "startTime is required");

        Client client = clientRepo.findById(dto.getClientId())
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Client not found"));
        Employee employee = employeeRepo.findById(dto.getEmployeeId())
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Employee not found"));
        Service service = serviceRepo.findById(dto.getServiceId())
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Service not found"));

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

        // Generiši token za SMS
        r.setConfirmationToken(java.util.UUID.randomUUID().toString());

        // VALIDACIJE
        validateBasics(r.getStartTime(), r.getEndTime());
        // (SALON HOURS)
        ensureWithinSalonHours(r.getStartTime(), r.getEndTime());
        ensureWithinEmployeeShift(employee, r.getStartTime(), r.getEndTime());

        // OVERLAP PROVERA
        if (reservationRepo.existsOverlapping(employee, r.getStartTime(), r.getEndTime(), ReservationStatus.CANCELED)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Reservation overlaps with an existing one.");
        }

        Reservation saved = reservationRepo.save(r);
        return toDto(saved);
    }

    public ReservationDto updateFromDto(Long id, ReservationDto dto) {
        Reservation existing = reservationRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Reservation not found: " + id));

        // update relacije (ako stižu)
        if (dto.getClientId() != null) {
            Client client = clientRepo.findById(dto.getClientId())
                    .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Client not found"));
            existing.setClient(client);
        }

        if (dto.getEmployeeId() != null) {
            Employee employee = employeeRepo.findById(dto.getEmployeeId())
                    .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Employee not found"));
            existing.setEmployee(employee);
        }

        if (dto.getServiceId() != null) {
            Service service = serviceRepo.findById(dto.getServiceId())
                    .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Service not found"));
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
            
            // OVERLAP PROVERA ZA UPDATE
            if (reservationRepo.existsOverlappingExcludingId(existing.getEmployee(), existing.getId(), 
                                                             existing.getStartTime(), existing.getEndTime(), 
                                                             ReservationStatus.CANCELED)) {
                throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Reservation overlaps with an existing one.");
            }
        } else {
            // bar osnovna provera vremena
            validateBasics(existing.getStartTime(), existing.getEndTime());
        }

        Reservation saved = reservationRepo.save(existing);
        return toDto(saved);
    }

    public void delete(Long id) {
        cancel(id);
    }
    // ======== VALIDACIJE ========

    private void validateBasics(LocalDateTime start, LocalDateTime end) {
        if (start == null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "StartTime is required");
        if (end == null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "EndTime is required");

        if (!end.isAfter(start)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "EndTime must be after StartTime");
        }

        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Reservation must be within the same day.");
        }
    }

    // (SALON HOURS) - izbriši ceo metod ako ne koristiš salonHoursService
    private void ensureWithinSalonHours(LocalDateTime start, LocalDateTime end) {
        LocalDate date = start.toLocalDate();
        var h = salonHoursService.getHoursForDate(date);

        if (!h.isOpen()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Salon is closed for selected date.");
        }

        // ako je salon otvoren, moraju biti podešene obe smene
        if (h.getFirstShiftStart() == null || h.getFirstShiftEnd() == null
                || h.getSecondShiftStart() == null || h.getSecondShiftEnd() == null) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Salon working hours not configured for selected date.");
        }

        LocalTime st = start.toLocalTime();
        LocalTime en = end.toLocalTime();

        boolean inFirstShift =
                !st.isBefore(h.getFirstShiftStart()) &&
                        !en.isAfter(h.getFirstShiftEnd());

        boolean inSecondShift =
                !st.isBefore(h.getSecondShiftStart()) &&
                        !en.isAfter(h.getSecondShiftEnd());

        if (!(inFirstShift || inSecondShift)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Reservation is outside salon working hours.");
        }
    }


    private void ensureWithinEmployeeShift(Employee employee, LocalDateTime start, LocalDateTime end) {
        LocalDate date = start.toLocalDate();

        if (vacationRepo.isOnVacation(employee.getId(), date)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Employee is on vacation on the selected date.");
        }

        ShiftType shift = shiftOverrideService.getEffectiveShift(employee.getId(), date);

        if (shift == ShiftType.OFF) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Employee does not work on selected date.");
        }

        var h = salonHoursService.getHoursForDate(date);
        if (!h.isOpen()) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Salon is closed for selected date.");

        LocalTime shiftStart;
        LocalTime shiftEnd;

        if (shift == ShiftType.FIRST) {
            shiftStart = h.getFirstShiftStart();
            shiftEnd   = h.getFirstShiftEnd();
        } else if (shift == ShiftType.SECOND) {
            shiftStart = h.getSecondShiftStart();
            shiftEnd   = h.getSecondShiftEnd();
        } else { // BOTH
            shiftStart = h.getFirstShiftStart();
            shiftEnd   = h.getSecondShiftEnd();
        }

        if (shiftStart == null || shiftEnd == null) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Salon shift hours not configured for selected date.");
        }

        LocalTime st = start.toLocalTime();
        LocalTime en = end.toLocalTime();

        if (st.isBefore(shiftStart) || en.isAfter(shiftEnd)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Reservation is outside employee shift.");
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
        dto.setServicePrice(r.getService().getPrice());
        dto.setPaid(r.isPaid());


        return dto;
    }


    // ovo su heleperi za time slot
    public List<TimeSlotDto> getEmployeeSlots(Long employeeId, Long serviceId, LocalDate date, int stepMinutes) {
        if (employeeId == null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "employeeId is required");
        if (serviceId == null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "serviceId is required");
        if (date == null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "date is required");
        if (stepMinutes <= 0) stepMinutes = 30;

        Employee employee = employeeRepo.findById(employeeId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Employee not found"));
        Service service = serviceRepo.findById(serviceId)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Service not found"));

        // 1) shift range
        ShiftRange range = getEmployeeShiftRange(employeeId, date);
        if (range.shiftType == ShiftType.OFF) {
            return java.util.Collections.emptyList(); // prazno ako ne radi
        }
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
        if (employeeId == null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "employeeId is required");
        if (date == null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "date is required");

        ShiftRange range = getEmployeeShiftRange(employeeId, date);
        ShiftRangeDto dto = new ShiftRangeDto();
        dto.setDate(date);
        dto.setStart(range.start);
        dto.setEnd(range.end);
        dto.setShift(range.shiftType.name());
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
            return new ShiftRange(null, null, shift);
        }

        var h = salonHoursService.getHoursForDate(date);
        if (!h.isOpen()) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Salon is closed for selected date.");

        if (h.getFirstShiftStart() == null || h.getFirstShiftEnd() == null
                || h.getSecondShiftStart() == null || h.getSecondShiftEnd() == null) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Salon working hours not configured for selected date.");
        }

        if (shift == ShiftType.FIRST)  return new ShiftRange(h.getFirstShiftStart(),  h.getFirstShiftEnd(), shift);
        if (shift == ShiftType.SECOND) return new ShiftRange(h.getSecondShiftStart(), h.getSecondShiftEnd(), shift);

        // BOTH: prikaz od početka prve do kraja druge
        return new ShiftRange(h.getFirstShiftStart(), h.getSecondShiftEnd(), shift);
    }




    private static class ShiftRange {
        final LocalTime start;
        final LocalTime end;
        final ShiftType shiftType;
        ShiftRange(LocalTime start, LocalTime end, ShiftType shiftType) {
            this.start = start;
            this.end = end;
            this.shiftType = shiftType;
        }
    }

    public ReservationDto cancel(Long id) {
        Reservation r = reservationRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Reservation not found: " + id));

        // ne može otkazati ako je već završen
        if (r.getStatus() == ReservationStatus.COMPLETED) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Ne može otkazivanje: termin je već završen.");
        }

        // ako je već otkazan, samo vrati
        if (r.getStatus() == ReservationStatus.CANCELED) {
            return toDto(r);
        }

        r.setStatus(ReservationStatus.CANCELED);
        Reservation saved = reservationRepo.save(r);
        return toDto(saved);
    }

    public ReservationDto complete(Long id) {
        Reservation r = reservationRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Reservation not found: " + id));

        // ne može završiti ako je otkazan
        if (r.getStatus() == ReservationStatus.CANCELED) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Ne može završetak: termin je otkazan.");
        }

        // ako je već završen, samo vrati
        if (r.getStatus() == ReservationStatus.COMPLETED) {
            return toDto(r);
        }

        r.setStatus(ReservationStatus.COMPLETED);
        Reservation saved = reservationRepo.save(r);
        return toDto(saved);
    }

    public String confirmByToken(String token) {
        Reservation r = reservationRepo.findByConfirmationToken(token)
                .orElseThrow(() -> new RuntimeException("Invalid confirmation token"));

        if (r.getStatus() == ReservationStatus.CANCELED) {
            return "Termin je otkazan i ne može biti potvrđen.";
        }

        r.setSmsConfirmed(true);
        reservationRepo.save(r);
        return "Hvala! Vaš termin je potvrđen za " +
               r.getStartTime().toLocalDate() + " u " +
               r.getStartTime().toLocalTime().toString().substring(0, 5) + ".";
    }

}
