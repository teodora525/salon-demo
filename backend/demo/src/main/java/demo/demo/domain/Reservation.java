package demo.demo.domain;

import demo.demo.enums.ReservationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "reservations")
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

    public Reservation(Long id, Client client, Employee employee, Service service, LocalDateTime startTime, LocalDateTime endTime, ReservationStatus status, String note, boolean smsReminderSent) {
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
