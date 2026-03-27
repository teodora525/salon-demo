package demo.demo.service;

import demo.demo.domain.Employee;
import demo.demo.domain.enums.Role;
import demo.demo.dto.EmployeeRequest;
import demo.demo.exception.ResourceNotFoundException;
import demo.demo.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    private String capitalize(String name) {
        if (name == null || name.isBlank()) return name;
        String trimmed = name.trim();
        return trimmed.substring(0, 1).toUpperCase() + trimmed.substring(1).toLowerCase();
    }

    @Transactional(readOnly = true)
    public List<Employee> getAllActive() {
        return employeeRepository.findByActiveTrue();
    }

    @Transactional(readOnly = true)
    public List<Employee> getByRole(Role role) {
        return employeeRepository.findByRoleAndActiveTrue(role);
    }

    @Transactional(readOnly = true)
    public Employee getById(UUID id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", id));
    }

    @Transactional
    public Employee create(EmployeeRequest request) {
        Employee employee = new Employee();
        employee.setFirstName(capitalize(request.getFirstName()));
        employee.setLastName(capitalize(request.getLastName()));
        employee.setPhoneNumber(request.getPhoneNumber());
        employee.setRole(request.getRole());
        employee.setDateOfBirth(request.getDateOfBirth());
        employee.setPatronSaintDay(request.getPatronSaintDay());
        employee.setMaxConcurrentAppts(request.getMaxConcurrentAppts());
        return employeeRepository.save(employee);
    }

    @Transactional
    public Employee update(UUID id, EmployeeRequest request) {
        Employee employee = getById(id);
        employee.setFirstName(capitalize(request.getFirstName()));
        employee.setLastName(capitalize(request.getLastName()));
        employee.setPhoneNumber(request.getPhoneNumber());
        employee.setRole(request.getRole());
        employee.setDateOfBirth(request.getDateOfBirth());
        employee.setPatronSaintDay(request.getPatronSaintDay());
        employee.setMaxConcurrentAppts(request.getMaxConcurrentAppts());
        return employeeRepository.save(employee);
    }

    @Transactional(readOnly = true)
    public List<Employee> getAllDeactivated() {
        return employeeRepository.findByActiveFalse();
    }

    @Transactional
    public void deactivate(UUID id) {
        Employee employee = getById(id);
        employee.setActive(false);
        employeeRepository.save(employee);
    }

    @Transactional
    public void reactivate(UUID id) {
        Employee employee = getById(id);
        employee.setActive(true);
        employeeRepository.save(employee);
    }
}
