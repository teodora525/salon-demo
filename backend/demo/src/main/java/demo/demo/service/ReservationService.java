package demo.demo.service;

import demo.demo.domain.Employee;
import demo.demo.domain.Reservation;
import demo.demo.domain.Service;
import demo.demo.domain.WorkingHours;
import demo.demo.enums.ReservationStatus;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.ReservationRepository;
import demo.demo.repository.ServiceRepository;
import demo.demo.repository.WorkingHoursRepository;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@org.springframework.stereotype.Service
public class ReservationService {

    private final ReservationRepository reservationRepo;
    private final EmployeeRepository employeeRepo;
    private final ServiceRepository serviceRepo;
    private final WorkingHoursRepository whRepo;

    public ReservationService(ReservationRepository reservationRepo,
                              EmployeeRepository employeeRepo,
                              ServiceRepository serviceRepo,
                              WorkingHoursRepository whRepo) {
        this.reservationRepo = reservationRepo;
        this.employeeRepo = employeeRepo;
        this.serviceRepo = serviceRepo;
        this.whRepo = whRepo;
    }

    public List<Reservation> findAll() {
        return reservationRepo.findAll();
    }

    public Reservation findById(Long id) {
        return reservationRepo.findById(id).orElseThrow(() -> new RuntimeException("Reservation not found: " + id));
    }

    public Reservation create(Reservation r) {
        // 1) Provera da su employee/service postavljeni (ako šalješ cele objekte sa fronta)
        Employee employee = employeeRepo.findById(r.getEmployee().getId())
                .orElseThrow(() -> new RuntimeException("Employee not found"));
        Service service = serviceRepo.findById(r.getService().getId())
                .orElseThrow(() -> new RuntimeException("Service not found"));

        r.setEmployee(employee);
        r.setService(service);

        // 2) Popuni endTime ako želiš automatski (po trajanju usluge)
        if (r.getEndTime() == null) {
            r.setEndTime(r.getStartTime().plusMinutes(service.getDuration()));
        }

        // 3) Provera working hours
        ensureWithinWorkingHours(employee, r.getStartTime(), r.getEndTime());

        // 4) Provera preklapanja termina (ignorisaćemo CANCELED)
        boolean overlap = reservationRepo.existsOverlapping(
                employee,
                r.getStartTime(),
                r.getEndTime(),
                ReservationStatus.CANCELED
        );
        if (overlap) {
            throw new RuntimeException("Employee already has reservation in that time slot.");
        }

        // 5) default status
        if (r.getStatus() == null) {
            r.setStatus(ReservationStatus.SCHEDULED);
        }

        return reservationRepo.save(r);
    }

    public Reservation update(Long id, Reservation updated) {
        Reservation existing = findById(id);

        existing.setStartTime(updated.getStartTime());
        existing.setEndTime(updated.getEndTime());
        existing.setStatus(updated.getStatus());
        existing.setNote(updated.getNote());

        // ako menjaš employee/service:
        if (updated.getEmployee() != null) {
            Employee employee = employeeRepo.findById(updated.getEmployee().getId())
                    .orElseThrow(() -> new RuntimeException("Employee not found"));
            existing.setEmployee(employee);
        }
        if (updated.getService() != null) {
            Service service = serviceRepo.findById(updated.getService().getId())
                    .orElseThrow(() -> new RuntimeException("Service not found"));
            existing.setService(service);

            if (existing.getEndTime() == null && existing.getStartTime() != null) {
                existing.setEndTime(existing.getStartTime().plusMinutes(service.getDuration()));
            }
        }

        ensureWithinWorkingHours(existing.getEmployee(), existing.getStartTime(), existing.getEndTime());

        boolean overlap = reservationRepo.existsOverlapping(
                existing.getEmployee(),
                existing.getStartTime(),
                existing.getEndTime(),
                ReservationStatus.CANCELED
        );
        if (overlap) {
            throw new RuntimeException("Employee already has reservation in that time slot.");
        }

        return reservationRepo.save(existing);
    }

    public void delete(Long id) {
        reservationRepo.deleteById(id);
    }

    private void ensureWithinWorkingHours(Employee employee, LocalDateTime start, LocalDateTime end) {
        DayOfWeek day = start.getDayOfWeek();

        WorkingHours wh = whRepo.findByEmployeeAndDayOfWeek(employee, day)
                .orElseThrow(() -> new RuntimeException("Working hours not set for employee/day"));

        LocalTime st = start.toLocalTime();
        LocalTime en = end.toLocalTime();

        if (st.isBefore(wh.getStartTime()) || en.isAfter(wh.getEndTime())) {
            throw new RuntimeException("Reservation is outside working hours.");
        }
    }
}
