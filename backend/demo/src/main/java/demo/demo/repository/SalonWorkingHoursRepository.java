package demo.demo.repository;

import demo.demo.domain.SalonWorkingHours;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.Optional;

public interface SalonWorkingHoursRepository extends JpaRepository<SalonWorkingHours, Long> {
    Optional<SalonWorkingHours> findByDayOfWeek(DayOfWeek dayOfWeek);
}
