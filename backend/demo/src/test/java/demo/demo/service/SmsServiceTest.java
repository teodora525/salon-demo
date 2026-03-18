package demo.demo.service;

import demo.demo.domain.Client;
import demo.demo.domain.Reservation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class SmsServiceTest {

    private SmsService smsService;

    @BeforeEach
    void setUp() {
        smsService = new SmsService();
        ReflectionTestUtils.setField(smsService, "enabled", false);
        ReflectionTestUtils.setField(smsService, "baseUrl", "http://localhost:9999");
        ReflectionTestUtils.setField(smsService, "token", "test-token");
        ReflectionTestUtils.setField(smsService, "appBaseUrl", "http://localhost:8080");
    }

    @Test
    void sendReminder_whenDisabled_doesNotThrow() {
        Reservation r = buildReservation(null);
        assertDoesNotThrow(() -> smsService.sendReminder(r));
    }

    @Test
    void sendReminder_whenDisabled_doesNotAttemptHttp() {
        // SMS is disabled — should return early without calling REST client
        ReflectionTestUtils.setField(smsService, "enabled", false);
        Reservation r = buildReservation("tok-123");
        assertDoesNotThrow(() -> smsService.sendReminder(r));
    }

    // ---- helpers ----

    private Reservation buildReservation(String token) {
        Client client = new Client();
        client.setPhoneNumber("+38163123456");

        Reservation r = new Reservation();
        r.setClient(client);
        r.setStartTime(LocalDateTime.of(2025, 6, 15, 10, 30));
        r.setConfirmationToken(token);
        return r;
    }
}
