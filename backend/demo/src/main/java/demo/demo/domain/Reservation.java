package demo.demo.domain;

import java.time.LocalDateTime;

import demo.demo.enums.ReservationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "reservations", indexes = {
    @Index(name = "idx_reservation_employee_start", columnList = "employee_id,start_time"),
    @Index(name = "idx_reservation_status", columnList = "status"),
    @Index(name = "idx_reservation_token", columnList = "confirmation_token")
})
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // KO DOLAZI
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;

    // KOD KOGA
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    // ŠTA SE RADI
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id", nullable = false)
    private Service service;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(nullable = false)
    private LocalDateTime endTime;

    // STATUS TERMINA
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReservationStatus status = ReservationStatus.SCHEDULED;

    // NAPOMENA
    @Column(columnDefinition = "TEXT")
    private String note;

    // DA LI JE POSLAT SMS PODSETNIK
    @Column(nullable = false)
    private boolean smsReminderSent = false;

    @Column(nullable = false)
    private boolean paid = false;

    @Column(length = 36, unique = true)
    private String confirmationToken;

    @Column(nullable = false)
    private boolean smsConfirmed = false;

    public Reservation(Long id, Client client, Employee employee, demo.demo.domain.Service service, LocalDateTime startTime, LocalDateTime endTime, ReservationStatus status, String note, boolean smsReminderSent) {
        this.id = id;
        this.client = client;
        this.employee = employee;
        this.service = service;
        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.note = note;
        this.smsReminderSent = smsReminderSent;
    }

    public Reservation() {}
}
