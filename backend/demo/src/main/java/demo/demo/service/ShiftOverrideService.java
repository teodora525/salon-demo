package demo.demo.service;

import demo.demo.domain.Employee;
import demo.demo.domain.ShiftOverride;
import demo.demo.dto.ShiftOverrideDto;
import demo.demo.enums.ShiftType;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.ShiftOverrideRepository;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

@Service
public class ShiftOverrideService {

    private final ShiftOverrideRepository repo;
    private final EmployeeRepository employeeRepo;
    private final ShiftAssignmentService shiftAssignmentService;

    public ShiftOverrideService(ShiftOverrideRepository repo, EmployeeRepository employeeRepo, ShiftAssignmentService shiftAssignmentService) {
        this.repo = repo;
        this.employeeRepo = employeeRepo;
        this.shiftAssignmentService = shiftAssignmentService;
    }

    public List<ShiftOverrideDto> getForEmployeeRange(Long employeeId, LocalDate from, LocalDate to) {
        return repo.findForEmployeeInRange(employeeId, from, to)
                .stream()
                .map(this::toDto)
                .toList();
    }

    public ShiftOverrideDto setOverride(Long employeeId, LocalDate date, ShiftType shift) {
        if (date == null) throw new RuntimeException("date is required");
        if (shift == null) throw new RuntimeException("shift is required");

        Employee e = employeeRepo.findById(employeeId)
                .orElseThrow(() -> new RuntimeException("Employee not found"));

        ShiftOverride so = repo.findByEmployeeIdAndDate(employeeId, date)
                .orElseGet(() -> {
                    ShiftOverride x = new ShiftOverride();
                    x.setEmployee(e);
                    x.setDate(date);
                    return x;
                });

        so.setShift(shift);
        so = repo.save(so);
        return toDto(so);
    }

    public void deleteOverride(Long employeeId, LocalDate date) {
        repo.findByEmployeeIdAndDate(employeeId, date)
                .ifPresent(repo::delete);
    }

    private ShiftOverrideDto toDto(ShiftOverride so) {
        ShiftOverrideDto dto = new ShiftOverrideDto();
        dto.setId(so.getId());
        dto.setEmployeeId(so.getEmployee().getId());
        dto.setDate(so.getDate());
        dto.setShift(so.getShift());
        return dto;
    }

    public ShiftType getEffectiveShift(Long employeeId, LocalDate date) {
        return repo.findByEmployeeIdAndDate(employeeId, date)
                .map(ShiftOverride::getShift)
                .orElseGet(() -> shiftAssignmentService.getShiftOrDefault(employeeId, date.getDayOfWeek(), ShiftType.OFF));
    }

}
