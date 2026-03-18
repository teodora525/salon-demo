package demo.demo.controller;

import demo.demo.domain.Employee;
import demo.demo.domain.EmployeeVacation;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.EmployeeVacationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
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
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));

        String startStr = body.get("startDate");
        String endStr = body.get("endDate");
        if (startStr == null || endStr == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "startDate and endDate are required");
        }
        LocalDate startDate;
        LocalDate endDate;
        try {
            startDate = LocalDate.parse(startStr);
            endDate = LocalDate.parse(endStr);
        } catch (DateTimeParseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid date format, expected YYYY-MM-DD");
        }

        if (endDate.isBefore(startDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "endDate must be after or equal to startDate");
        }

        EmployeeVacation vacation = new EmployeeVacation(employee, startDate, endDate);
        return vacationRepo.save(vacation);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long employeeId, @PathVariable Long id) {
        EmployeeVacation vacation = vacationRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vacation not found"));

        if (!vacation.getEmployee().getId().equals(employeeId)) {
            return ResponseEntity.status(403).build();
        }

        vacationRepo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
