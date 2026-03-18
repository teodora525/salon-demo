package demo.demo.service;

import demo.demo.domain.Client;
import demo.demo.domain.Employee;
import demo.demo.domain.Reservation;
import demo.demo.domain.Service;
import demo.demo.enums.ReservationStatus;
import demo.demo.repository.ClientRepository;
import demo.demo.repository.EmployeeRepository;
import demo.demo.repository.EmployeeVacationRepository;
import demo.demo.repository.ReservationRepository;
import demo.demo.repository.ServiceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationServiceConfirmByTokenTest {

    @Mock private ReservationRepository reservationRepo;
    @Mock private ClientRepository clientRepo;
    @Mock private EmployeeRepository employeeRepo;
    @Mock private ServiceRepository serviceRepo;
    @Mock private SalonHoursService salonHoursService;
    @Mock private ShiftOverrideService shiftOverrideService;
    @Mock private EmployeeVacationRepository vacationRepo;

    @InjectMocks
    private ReservationService reservationService;

    @Test
    void confirmByToken_success_setsConfirmedAndReturnsMessage() {
        Reservation r = buildReservation("valid-token", ReservationStatus.SCHEDULED);
        when(reservationRepo.findByConfirmationToken("valid-token")).thenReturn(Optional.of(r));
        when(reservationRepo.save(r)).thenReturn(r);

        String result = reservationService.confirmByToken("valid-token");

        assertTrue(r.isSmsConfirmed());
        verify(reservationRepo).save(r);
        assertTrue(result.contains("potvrđen"), "Expected confirmation message, got: " + result);
    }

    @Test
    void confirmByToken_canceledReservation_doesNotConfirmAndReturnsMessage() {
        Reservation r = buildReservation("canceled-token", ReservationStatus.CANCELED);
        when(reservationRepo.findByConfirmationToken("canceled-token")).thenReturn(Optional.of(r));

        String result = reservationService.confirmByToken("canceled-token");

        assertFalse(r.isSmsConfirmed());
        verify(reservationRepo, never()).save(any());
        assertTrue(result.contains("otkazan"), "Expected canceled message, got: " + result);
    }

    @Test
    void confirmByToken_invalidToken_throwsNotFoundException() {
        when(reservationRepo.findByConfirmationToken("bad-token")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> reservationService.confirmByToken("bad-token"));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Invalid confirmation token"));
        verify(reservationRepo, never()).save(any());
    }

    // ---- helper ----

    private Reservation buildReservation(String token, ReservationStatus status) {
        Client client = new Client();
        client.setPhoneNumber("+38163000000");

        Employee employee = new Employee();
        employee.setName("Test");
        employee.setLastName("Employee");

        Service service = new Service();
        service.setName("Test Service");
        service.setDuration(30);

        Reservation r = new Reservation();
        r.setClient(client);
        r.setEmployee(employee);
        r.setService(service);
        r.setStartTime(LocalDateTime.of(2026, 3, 20, 10, 0));
        r.setEndTime(LocalDateTime.of(2026, 3, 20, 10, 30));
        r.setStatus(status);
        r.setConfirmationToken(token);
        r.setSmsConfirmed(false);
        return r;
    }
}
