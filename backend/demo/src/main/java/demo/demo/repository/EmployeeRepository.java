package demo.demo.repository;

import demo.demo.domain.Employee;
import demo.demo.domain.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, UUID> {

    List<Employee> findBySalonIdAndActiveTrue(UUID salonId);

    List<Employee> findBySalonIdAndActiveFalse(UUID salonId);

    List<Employee> findBySalonIdAndRoleAndActiveTrue(UUID salonId, Role role);

    Optional<Employee> findByIdAndSalonId(UUID id, UUID salonId);

    boolean existsBySalonIdAndPhoneNumber(UUID salonId, String phoneNumber);
}
