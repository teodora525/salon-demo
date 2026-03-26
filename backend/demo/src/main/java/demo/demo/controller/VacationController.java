package demo.demo.controller;

import demo.demo.domain.VacationPeriod;
import demo.demo.service.VacationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/employees/{employeeId}/vacations")
@RequiredArgsConstructor
public class VacationController {

    private final VacationService vacationService;

    @GetMapping
    public List<VacationPeriod> getAll(@PathVariable UUID employeeId) {
        return vacationService.getByEmployee(employeeId);
    }
}
