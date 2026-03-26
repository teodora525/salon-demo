package demo.demo.repository;

import demo.demo.domain.Service;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ServiceRepository extends JpaRepository<Service, UUID> {

    List<Service> findByActiveTrue();
    List<Service> findByActiveFalse();

    Optional<Service> findByCode(String code);

    boolean existsByCode(String code);
}
