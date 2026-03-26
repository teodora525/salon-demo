package demo.demo.repository;

import demo.demo.domain.Notification;
import demo.demo.domain.enums.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Optional<Notification> findByAppointmentId(UUID appointmentId);

    List<Notification> findByStatusAndScheduledTimeBetween(
            NotificationStatus status, LocalDateTime from, LocalDateTime to);
}
