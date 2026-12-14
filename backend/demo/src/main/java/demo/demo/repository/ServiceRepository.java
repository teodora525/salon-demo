package demo.demo.repository;

import demo.demo.domain.Service;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ServiceRepository extends JpaRepository<Service, UUID> {

    List<Service> findBySalonIdAndActiveTrue(UUID salonId);

    List<Service> findBySalonIdAndActiveFalse(UUID salonId);

    Optional<Service> findByIdAndSalonId(UUID id, UUID salonId);

    Optional<Service> findBySalonIdAndCode(UUID salonId, String code);

    boolean existsBySalonIdAndCode(UUID salonId, String code);
}
