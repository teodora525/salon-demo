package demo.demo.repository;

import demo.demo.domain.SalonSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalonSettingsRepository extends JpaRepository<SalonSettings, Long> {
}
