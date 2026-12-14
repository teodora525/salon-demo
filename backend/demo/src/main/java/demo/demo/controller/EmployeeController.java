package demo.demo.controller;

import demo.demo.domain.Employee;
import demo.demo.domain.enums.Role;
import demo.demo.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Authenticated read-only employee endpoints (scoped to current salon).
 * Write operations (create, update, delete) are under /api/admin/employees
 * and require SALON_OWNER / MANAGER / SUPER_ADMIN roles.
 */
@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @GetMapping
    public List<Employee> getAll(@RequestParam(required = false) Role role) {
        if (role != null) {
            return employeeService.getByRole(role);
        }
        return employeeService.getAllActive();
    }

    @GetMapping("/{id}")
    public Employee getById(@PathVariable UUID id) {
        return employeeService.getById(id);
    }
}
