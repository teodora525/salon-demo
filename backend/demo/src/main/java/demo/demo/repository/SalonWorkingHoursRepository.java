package demo.demo.repository;

import demo.demo.domain.SalonWorkingHours;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SalonWorkingHoursRepository extends JpaRepository<SalonWorkingHours, UUID> {

    Optional<SalonWorkingHours> findByDayOfWeek(DayOfWeek dayOfWeek);
}
