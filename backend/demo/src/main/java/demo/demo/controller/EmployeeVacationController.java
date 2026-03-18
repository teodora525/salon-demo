package demo.demo.controller;

import demo.demo.domain.Employee;
import demo.demo.domain.EmployeeVacation;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.EmployeeVacationRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/employees/{employeeId}/vacations")
public class EmployeeVacationController {

    private final EmployeeVacationRepository vacationRepo;
    private final EmployeeRepository employeeRepo;

    public EmployeeVacationController(EmployeeVacationRepository vacationRepo,
                                      EmployeeRepository employeeRepo) {
        this.vacationRepo = vacationRepo;
        this.employeeRepo = employeeRepo;
    }

    @GetMapping
    public List<EmployeeVacation> list(@PathVariable Long employeeId) {
        return vacationRepo.findByEmployeeId(employeeId);
    }

    @PostMapping
    public EmployeeVacation create(
            @PathVariable Long employeeId,
            @RequestBody Map<String, String> body
    ) {
        Employee employee = employeeRepo.findById(employeeId)
                .orElseThrow(() -> new RuntimeException("Employee not found"));

        LocalDate startDate = LocalDate.parse(body.get("startDate"));
        LocalDate endDate = LocalDate.parse(body.get("endDate"));

        if (endDate.isBefore(startDate)) {
            throw new RuntimeException("endDate must be after or equal to startDate");
        }

        EmployeeVacation vacation = new EmployeeVacation(employee, startDate, endDate);
        return vacationRepo.save(vacation);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long employeeId, @PathVariable Long id) {
        EmployeeVacation vacation = vacationRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Vacation not found"));

        if (!vacation.getEmployee().getId().equals(employeeId)) {
            return ResponseEntity.status(403).build();
        }

        vacationRepo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
