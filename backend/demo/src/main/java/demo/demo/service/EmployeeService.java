package demo.demo.service;

import demo.demo.domain.Employee;
import org.springframework.stereotype.Service;
import demo.demo.repository.EmployeeRepository;

import java.util.List;

@Service
public class EmployeeService {

    private final EmployeeRepository repo;

    public EmployeeService(EmployeeRepository repo) {
        this.repo = repo;
    }

    public List<Employee> findAll() {
        return repo.findAllByActiveTrue();
    }

    public Employee create(Employee e) {
        return repo.save(e);
    }

    public Employee update(Long id, Employee updated) {
        Employee existing = findById(id);
        existing.setName(updated.getName());
        existing.setLastName(updated.getLastName());
        existing.setPhoneNumber(updated.getPhoneNumber());
        existing.setRole(updated.getRole());
        existing.setSlava(updated.getSlava());
        existing.setVacation(updated.getVacation());
        return repo.save(existing);
    }

    public void delete(Long id) {
        Employee e = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Employee not found: " + id));

        e.setActive(false);
        repo.save(e);
    }

    public Employee findById(Long id) {
        Employee e = repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Employee not found: " + id));
        if (!e.isActive()) throw new RuntimeException("Employee is deactivated: " + id);
        return e;
    }

}
