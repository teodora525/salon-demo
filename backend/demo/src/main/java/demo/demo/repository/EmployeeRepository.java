package demo.demo.repository;

import demo.demo.domain.Employee;
import demo.demo.domain.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, UUID> {

    List<Employee> findByActiveTrue();

    List<Employee> findByActiveFalse();

    List<Employee> findByRoleAndActiveTrue(Role role);

    boolean existsByPhoneNumber(String phoneNumber);
}
