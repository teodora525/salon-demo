package demo.demo.service;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import demo.demo.domain.Client;
import demo.demo.domain.Reservation;
import demo.demo.enums.ReservationStatus;
import demo.demo.repository.ReservationRepository;

@ExtendWith(MockitoExtension.class)
class SmsReminderSchedulerTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private SmsService smsService;

    @InjectMocks
    private SmsReminderScheduler scheduler;

    @Test
    void sendSmsReminders_marksReservationSent_onSuccess() {
        Reservation r = buildReservation();
        when(reservationRepository.findForSmsReminder(any(), any(), eq(ReservationStatus.SCHEDULED)))
                .thenReturn(List.of(r));

        scheduler.sendSmsReminders();

        verify(smsService).sendReminder(r);
        assertTrue(r.isSmsReminderSent());
    }

    @Test
    void sendSmsReminders_continuesOnSmsFailure() {
        Reservation r1 = buildReservation();
        Reservation r2 = buildReservation();

        when(reservationRepository.findForSmsReminder(any(), any(), eq(ReservationStatus.SCHEDULED)))
                .thenReturn(List.of(r1, r2));

        doThrow(new RuntimeException("SMS gateway error")).when(smsService).sendReminder(r1);

        assertDoesNotThrow(() -> scheduler.sendSmsReminders());

        // r1 failed — should NOT be marked sent
        assertFalse(r1.isSmsReminderSent());
        // r2 succeeded
        verify(smsService).sendReminder(r2);
        assertTrue(r2.isSmsReminderSent());
    }

    // ---- helper ----

    private Reservation buildReservation() {
        Client client = new Client();
        client.setPhoneNumber("+38163000000");

        Reservation r = new Reservation();
        r.setClient(client);
        r.setStartTime(LocalDateTime.now().plusHours(20));
        r.setStatus(ReservationStatus.SCHEDULED);
        r.setSmsReminderSent(false);
        return r;
    }
}
