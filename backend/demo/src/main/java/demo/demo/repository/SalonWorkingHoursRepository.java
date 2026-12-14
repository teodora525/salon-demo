package demo.demo.repository;

import demo.demo.domain.SalonWorkingHours;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SalonWorkingHoursRepository extends JpaRepository<SalonWorkingHours, UUID> {

    List<SalonWorkingHours> findBySalonId(UUID salonId);

    Optional<SalonWorkingHours> findBySalonIdAndDayOfWeek(UUID salonId, DayOfWeek dayOfWeek);
}
