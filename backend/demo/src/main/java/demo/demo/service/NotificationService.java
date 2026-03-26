package demo.demo.service;

import demo.demo.domain.Appointment;
import demo.demo.domain.Notification;
import demo.demo.domain.enums.AppointmentStatus;
import demo.demo.domain.enums.NotificationStatus;
import demo.demo.repository.AppointmentRepository;
import demo.demo.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Handles SMS reminder lifecycle:
 *
 * 1. A cron job runs every 15 minutes scanning for SCHEDULED/CONFIRMED appointments
 *    starting in approximately 24 hours.
 * 2. For each match, a Notification record is created (PENDING → SENT/FAILED).
 * 3. The SMS contains the appointment's uniqueConfirmToken link.
 * 4. When the client clicks the link, AppointmentService.confirmArrival() is called,
 *    transitioning the appointment status to CONFIRMED.
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final NotificationRepository notificationRepository;
    private final AppointmentRepository appointmentRepository;
    private final SmsGatewayService smsGatewayService;

    @Value("${app.confirmation.base-url}")
    private String confirmationBaseUrl;

    /**
     * Cron job: runs every 15 minutes.
     * Scans for SCHEDULED or CONFIRMED appointments whose start time is ~24 hours from now
     * (within a ±8 minute window to avoid gaps between runs).
     */
    @Scheduled(cron = "0 */15 * * * *")
    @Transactional
    public void scanAndSendReminders() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowStart = now.plusHours(24).minusMinutes(8);
        LocalDateTime windowEnd = now.plusHours(24).plusMinutes(8);

        log.info("Scanning for appointments between {} and {}", windowStart, windowEnd);

        List<Appointment> upcoming = appointmentRepository
                .findByStartTimeBetween(windowStart, windowEnd);

        for (Appointment appointment : upcoming) {
            if (appointment.getStatus() != AppointmentStatus.SCHEDULED
                    && appointment.getStatus() != AppointmentStatus.CONFIRMED) {
                continue;
            }

            // Skip if reminder already sent for this appointment
            if (notificationRepository.findByAppointmentId(appointment.getId()).isPresent()) {
                continue;
            }

            try {
                sendReminderForAppointment(appointment);
            } catch (Exception e) {
                log.error("Failed to send reminder for appointment {}: {}",
                        appointment.getId(), e.getMessage());
            }
        }
    }

    /**
     * Creates a Notification record and sends the SMS using the appointment's
     * uniqueConfirmToken (set at booking time on the Appointment entity).
     */
    private void sendReminderForAppointment(Appointment appointment) {
        String confirmationLink = confirmationBaseUrl + "/"
                + appointment.getUniqueConfirmToken();

        Notification notification = new Notification();
        notification.setAppointment(appointment);
        notification.setScheduledTime(appointment.getStartTime());
        notification.setStatus(NotificationStatus.PENDING);

        String time = appointment.getStartTime().toLocalTime().format(TIME_FMT);
        String clientPhone = appointment.getClient().getPhoneNumber();
        String message = "Podsetnik: imate zakazan termin sutra u " + time
                + ". Potvrdite dolazak: " + confirmationLink;

        boolean sent = smsGatewayService.send(clientPhone, message);

        if (sent) {
            notification.setStatus(NotificationStatus.SENT);
            notification.setSentAt(LocalDateTime.now());
            log.info("Reminder sent for appointment {} to {}", appointment.getId(), clientPhone);
        } else {
            notification.setStatus(NotificationStatus.FAILED);
            log.warn("Reminder failed for appointment {} to {}", appointment.getId(), clientPhone);
        }

        notificationRepository.save(notification);
    }
}
