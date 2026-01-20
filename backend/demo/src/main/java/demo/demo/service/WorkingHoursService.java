package demo.demo.service;

import demo.demo.domain.Employee;
import demo.demo.domain.WorkingHours;
import demo.demo.dto.WorkingHoursDto;
import demo.demo.enums.ShiftType;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.WorkingHoursRepository;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.util.List;

@Service
public class WorkingHoursService {

    private final WorkingHoursRepository whRepo;
    private final EmployeeRepository employeeRepo;

    public WorkingHoursService(WorkingHoursRepository whRepo, EmployeeRepository employeeRepo) {
        this.whRepo = whRepo;
        this.employeeRepo = employeeRepo;
    }

    public List<WorkingHoursDto> getForEmployee(Long employeeId) {
        Employee e = employeeRepo.findById(employeeId).orElseThrow();
        return whRepo.findAllByEmployee(e).stream().map(this::toDto).toList();
    }

    public WorkingHoursDto setShift(Long employeeId, DayOfWeek day, ShiftType shift) {
        Employee e = employeeRepo.findById(employeeId).orElseThrow();

        WorkingHours wh = whRepo.findByEmployeeAndDayOfWeek(e, day).orElseGet(() -> {
            WorkingHours x = new WorkingHours();
            x.setEmployee(e);
            x.setDayOfWeek(day);
            return x;
        });

        wh.setShift(shift);
        // start/end se popune kroz @PrePersist/@PreUpdate
        wh = whRepo.save(wh);

        return toDto(wh);
    }

    private WorkingHoursDto toDto(WorkingHours wh) {
        WorkingHoursDto dto = new WorkingHoursDto();
        dto.setId(wh.getId());
        dto.setEmployeeId(wh.getEmployee().getId());
        dto.setDayOfWeek(wh.getDayOfWeek());
        dto.setShift(wh.getShift());
        return dto;
    }
}
