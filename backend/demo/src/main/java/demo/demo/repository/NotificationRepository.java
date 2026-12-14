package demo.demo.repository;

import demo.demo.domain.Notification;
import demo.demo.domain.enums.NotificationStatus;
import demo.demo.domain.enums.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    Optional<Notification> findByAppointmentIdAndNotificationType(UUID appointmentId, NotificationType type);

    List<Notification> findBySalonIdAndStatusAndScheduledTimeBetween(
            UUID salonId, NotificationStatus status, LocalDateTime from, LocalDateTime to);
}
