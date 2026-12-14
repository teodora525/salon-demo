package demo.demo.service;

import demo.demo.domain.Appointment;
import demo.demo.domain.Notification;
import demo.demo.domain.Salon;
import demo.demo.domain.enums.AppointmentStatus;
import demo.demo.domain.enums.NotificationStatus;
import demo.demo.domain.enums.NotificationType;
import demo.demo.domain.enums.SalonStatus;
import demo.demo.repository.AppointmentRepository;
import demo.demo.repository.NotificationRepository;
import demo.demo.repository.SalonRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Multi-tenant SMS reminder scheduler.
 * Iterates over active salons, respects each salon's timezone,
 * and uses the salon's dynamic name in SMS messages.
 */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final NotificationRepository notificationRepository;
    private final AppointmentRepository appointmentRepository;
    private final SalonRepository salonRepository;
    private final SmsGatewayService smsGatewayService;

    @Value("${app.base-url}")
    private String appBaseUrl;

    @Scheduled(cron = "0 */15 * * * *")
    @Transactional
    public void scanAndSendReminders() {
        List<Salon> activeSalons = salonRepository.findByActiveTrueAndStatusIn(
                List.of(SalonStatus.TRIAL, SalonStatus.ACTIVE));

        for (Salon salon : activeSalons) {
            scanWindowForSalon(salon, 24, NotificationType.REMINDER_24H);
            scanWindowForSalon(salon, 3, NotificationType.REMINDER_3H);
        }
    }

    private void scanWindowForSalon(Salon salon, int hoursAhead, NotificationType type) {
        ZoneId zoneId;
        try {
            zoneId = ZoneId.of(salon.getTimezone() != null ? salon.getTimezone() : "Europe/Belgrade");
        } catch (Exception e) {
            zoneId = ZoneId.of("Europe/Belgrade");
        }

        LocalDateTime now = LocalDateTime.now(zoneId);
        LocalDateTime windowStart = now.plusHours(hoursAhead).minusMinutes(8);
        LocalDateTime windowEnd = now.plusHours(hoursAhead).plusMinutes(8);

        List<Appointment> upcoming = appointmentRepository
                .findBySalonIdAndStartTimeBetween(salon.getId(), windowStart, windowEnd);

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
                sendReminderForAppointment(salon, appointment, type);
            } catch (Exception e) {
                log.error("Failed to send {} reminder for salon {} appointment {}: {}",
                        type, salon.getId(), appointment.getId(), e.getMessage());
            }
        }
    }

    private void sendReminderForAppointment(Salon salon, Appointment appointment, NotificationType type) {
        String token = appointment.getUniqueConfirmToken();
        String confirmLink = appBaseUrl + "/confirm/" + token;
        String cancelLink = appBaseUrl + "/cancel/" + token;

        String time = appointment.getStartTime().toLocalTime().format(TIME_FMT);
        String date = appointment.getStartTime().toLocalDate().format(DATE_FMT);
        String serviceName = appointment.getService().getName();
        String clientPhone = appointment.getClient().getPhoneNumber();
        String salonName = salon.getName();

        String message;
        if (type == NotificationType.REMINDER_24H) {
            message = "✂\uFE0F " + salonName + "\n\n"
                    + "Poštovani/a, imate zakazan termin sutra:\n"
                    + "\uD83D\uDCC5 " + date + " u " + time + "\n"
                    + "\uD83D\uDC87 " + serviceName + "\n\n"
                    + "✅ Potvrdite dolazak:\n" + confirmLink + "\n\n"
                    + "❌ Otkažite termin:\n" + cancelLink + "\n\n"
                    + "Hvala na poverenju! \uD83D\uDC9C";
        } else {
            message = "✂\uFE0F " + salonName + "\n\n"
                    + "Podsetnik: Vaš termin je za 3 sata!\n"
                    + "\uD83D\uDCC5 " + date + " u " + time + "\n"
                    + "\uD83D\uDC87 " + serviceName + "\n\n"
                    + "✅ Potvrdite dolazak:\n" + confirmLink + "\n\n"
                    + "❌ Otkažite termin:\n" + cancelLink + "\n\n"
                    + "Vidimo se! \uD83D\uDC9C";
        }

        Notification notification = new Notification();
        notification.setSalonId(salon.getId());
        notification.setAppointment(appointment);
        notification.setNotificationType(type);
        notification.setScheduledTime(appointment.getStartTime());
        notification.setStatus(NotificationStatus.PENDING);

        boolean sent = smsGatewayService.send(clientPhone, message);

        if (sent) {
            notification.setStatus(NotificationStatus.SENT);
            notification.setSentAt(LocalDateTime.now());
            log.info("{} reminder sent for salon '{}' appointment {} to {}",
                    type, salonName, appointment.getId(), clientPhone);
        } else {
            notification.setStatus(NotificationStatus.FAILED);
            log.warn("{} reminder failed for salon '{}' appointment {} to {}",
                    type, salonName, appointment.getId(), clientPhone);
        }

        notificationRepository.save(notification);
    }
}
