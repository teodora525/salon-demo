package demo.demo.repository;

import demo.demo.domain.SalonConfiguration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SalonConfigurationRepository extends JpaRepository<SalonConfiguration, UUID> {

    Optional<SalonConfiguration> findFirstBy();
}
