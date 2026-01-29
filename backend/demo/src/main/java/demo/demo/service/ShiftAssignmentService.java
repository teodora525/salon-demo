package demo.demo.service;

import demo.demo.domain.Employee;
import demo.demo.domain.ShiftAssignment;
import demo.demo.dto.ShiftAssignmentDto;
import demo.demo.enums.ShiftType;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.ShiftAssignmentRepository;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.util.List;

@Service
public class ShiftAssignmentService {

    private final ShiftAssignmentRepository repo;
    private final EmployeeRepository employeeRepo;

    public ShiftAssignmentService(ShiftAssignmentRepository repo,
                                  EmployeeRepository employeeRepo) {
        this.repo = repo;
        this.employeeRepo = employeeRepo;
    }

    // Settings ekran – prikaz svih smena za dan u nedelji
    public List<ShiftAssignmentDto> getForDay(DayOfWeek dayOfWeek) {
        return repo.findAllForDay(dayOfWeek)
                .stream()
                .map(this::toDto)
                .toList();
    }

    // Vlasnik podešava smenu (FIRST / SECOND / OFF)
    public ShiftAssignmentDto setShift(Long employeeId,
                                       DayOfWeek dayOfWeek,
                                       ShiftType shift) {

        Employee employee = employeeRepo.findById(employeeId)
                .orElseThrow(() -> new RuntimeException("Employee not found"));

        ShiftAssignment sa = repo
                .findByEmployeeAndDayOfWeek(employee, dayOfWeek)
                .orElseGet(() -> {
                    ShiftAssignment x = new ShiftAssignment();
                    x.setEmployee(employee);
                    x.setDayOfWeek(dayOfWeek);
                    return x;
                });

        sa.setShift(shift);
        sa = repo.save(sa);

        return toDto(sa);
    }

    // Koristi ReservationService – mora postojati smena
    public ShiftType getShiftOrThrow(Long employeeId, DayOfWeek dayOfWeek) {
        ShiftAssignment sa = repo
                .findByEmployeeIdAndDayOfWeek(employeeId, dayOfWeek)
                .orElseThrow(() ->
                        new RuntimeException("Shift not set for employee/day")
                );

        return sa.getShift();
    }

    private ShiftAssignmentDto toDto(ShiftAssignment sa) {
        ShiftAssignmentDto dto = new ShiftAssignmentDto();
        dto.setId(sa.getId());
        dto.setEmployeeId(sa.getEmployee().getId());
        dto.setEmployeeName(
                sa.getEmployee().getName() + " " + sa.getEmployee().getLastName()
        );
        dto.setDayOfWeek(sa.getDayOfWeek());
        dto.setShift(sa.getShift());
        return dto;
    }

    public ShiftType getShiftOrDefault(Long employeeId, DayOfWeek day, ShiftType def) {
        return repo.findByEmployeeIdAndDayOfWeek(employeeId, day)
                .map(x -> x.getShift())
                .orElse(def);
    }

}
