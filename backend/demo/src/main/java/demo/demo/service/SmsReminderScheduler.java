package demo.demo.service;

import demo.demo.domain.Reservation;
import demo.demo.enums.ReservationStatus;
import demo.demo.repository.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SmsReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(SmsReminderScheduler.class);

    private final ReservationRepository reservationRepository;
    private final SmsService smsService;

    @Scheduled(fixedRate = 5 * 60 * 1000) // na 5 minuta
    @Transactional
    public void sendSmsReminders() {

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime from = now.plusHours(24).minusMinutes(2);
        LocalDateTime to   = now.plusHours(24).plusMinutes(2);

        List<Reservation> list = reservationRepository
                .findForSmsReminder(from, to, ReservationStatus.SCHEDULED);

        for (Reservation r : list) {
            try {
                smsService.sendReminder(r);
                r.setSmsReminderSent(true);
            } catch (Exception e) {
                // Log failed SMS attempt and continue
                log.error("Failed to send reminder for reservation {}", r.getId(), e);
            }
        }
    }
}
