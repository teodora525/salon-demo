package demo.demo.service;

import demo.demo.domain.Employee;
import demo.demo.domain.WorkingHours;
import org.springframework.stereotype.Service;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.WorkingHoursRepository;

import java.util.List;

@Service
public class WorkingHoursService {

    private final WorkingHoursRepository whRepo;
    private final EmployeeRepository employeeRepo;

    public WorkingHoursService(WorkingHoursRepository whRepo, EmployeeRepository employeeRepo) {
        this.whRepo = whRepo;
        this.employeeRepo = employeeRepo;
    }

    public List<WorkingHours> findAll() {
        return whRepo.findAll();
    }

    public WorkingHours findById(Long id) {
        return whRepo.findById(id).orElseThrow(() -> new RuntimeException("WorkingHours not found: " + id));
    }

    public WorkingHours create(Long employeeId, WorkingHours wh) {
        Employee employee = employeeRepo.findById(employeeId)
                .orElseThrow(() -> new RuntimeException("Employee not found: " + employeeId));
        wh.setEmployee(employee);
        return whRepo.save(wh);
    }

    public WorkingHours update(Long id, WorkingHours updated) {
        WorkingHours existing = findById(id);
        existing.setDayOfWeek(updated.getDayOfWeek());
        existing.setStartTime(updated.getStartTime());
        existing.setEndTime(updated.getEndTime());
        return whRepo.save(existing);
    }

    public void delete(Long id) {
        whRepo.deleteById(id);
    }

//    public WorkingHours getFor(Employee employee, DayOfWeek dayOfWeek) {
//        return whRepo.findByEmployeeAndDayOfWeek(employee, dayOfWeek)
//                .orElseThrow(() -> new RuntimeException("Working hours not defined for employee/day"));
//    }
}
