package demo.demo.service;

import demo.demo.domain.Appointment;
import demo.demo.domain.Notification;
import demo.demo.domain.enums.AppointmentStatus;
import demo.demo.domain.enums.NotificationStatus;
import demo.demo.domain.enums.NotificationType;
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
 *    starting in approximately 24 hours and 3 hours.
 * 2. For each match, a Notification record is created (PENDING → SENT/FAILED).
 * 3. The SMS contains confirm and cancel links using the appointment's uniqueConfirmToken.
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final NotificationRepository notificationRepository;
    private final AppointmentRepository appointmentRepository;
    private final SmsGatewayService smsGatewayService;

    @Value("${app.base-url}")
    private String appBaseUrl;

    /**
     * Cron job: runs every 15 minutes.
     * Scans for appointments ~24h and ~3h from now and sends reminders.
     */
    @Scheduled(cron = "0 */15 * * * *")
    @Transactional
    public void scanAndSendReminders() {
        scanWindow(24, NotificationType.REMINDER_24H);
        scanWindow(3, NotificationType.REMINDER_3H);
    }

    private void scanWindow(int hoursAhead, NotificationType type) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowStart = now.plusHours(hoursAhead).minusMinutes(8);
        LocalDateTime windowEnd = now.plusHours(hoursAhead).plusMinutes(8);

        log.info("Scanning {} for appointments between {} and {}", type, windowStart, windowEnd);

        List<Appointment> upcoming = appointmentRepository
                .findByStartTimeBetween(windowStart, windowEnd);

        for (Appointment appointment : upcoming) {
            if (appointment.getStatus() != AppointmentStatus.SCHEDULED
                    && appointment.getStatus() != AppointmentStatus.CONFIRMED) {
                continue;
            }

            if (notificationRepository.findByAppointmentIdAndNotificationType(
                    appointment.getId(), type).isPresent()) {
                continue;
            }

            try {
                sendReminderForAppointment(appointment, type);
            } catch (Exception e) {
                log.error("Failed to send {} reminder for appointment {}: {}",
                        type, appointment.getId(), e.getMessage());
            }
        }
    }

    private void sendReminderForAppointment(Appointment appointment, NotificationType type) {
        String token = appointment.getUniqueConfirmToken();
        String confirmLink = appBaseUrl + "/confirm/" + token;
        String cancelLink = appBaseUrl + "/cancel/" + token;

        String time = appointment.getStartTime().toLocalTime().format(TIME_FMT);
        String date = appointment.getStartTime().toLocalDate().format(DATE_FMT);
        String serviceName = appointment.getService().getName();
        String clientPhone = appointment.getClient().getPhoneNumber();

        String message;
        if (type == NotificationType.REMINDER_24H) {
            message = "✂\uFE0F Studio Ivana Kika\n\n"
                    + "Poštovani/a, imate zakazan termin sutra:\n"
                    + "\uD83D\uDCC5 " + date + " u " + time + "\n"
                    + "\uD83D\uDC87 " + serviceName + "\n\n"
                    + "✅ Potvrdite dolazak:\n" + confirmLink + "\n\n"
                    + "❌ Otkažite termin:\n" + cancelLink + "\n\n"
                    + "Hvala na poverenju! \uD83D\uDC9C";
        } else {
            message = "✂\uFE0F Studio Ivana Kika\n\n"
                    + "Podsetnik: Vaš termin je za 3 sata!\n"
                    + "\uD83D\uDCC5 " + date + " u " + time + "\n"
                    + "\uD83D\uDC87 " + serviceName + "\n\n"
                    + "✅ Potvrdite dolazak:\n" + confirmLink + "\n\n"
                    + "❌ Otkažite termin:\n" + cancelLink + "\n\n"
                    + "Vidimo se! \uD83D\uDC9C";
        }

        Notification notification = new Notification();
        notification.setAppointment(appointment);
        notification.setNotificationType(type);
        notification.setScheduledTime(appointment.getStartTime());
        notification.setStatus(NotificationStatus.PENDING);

        boolean sent = smsGatewayService.send(clientPhone, message);

        if (sent) {
            notification.setStatus(NotificationStatus.SENT);
            notification.setSentAt(LocalDateTime.now());
            log.info("{} reminder sent for appointment {} to {}", type, appointment.getId(), clientPhone);
        } else {
            notification.setStatus(NotificationStatus.FAILED);
            log.warn("{} reminder failed for appointment {} to {}", type, appointment.getId(), clientPhone);
        }

        notificationRepository.save(notification);
    }
}
