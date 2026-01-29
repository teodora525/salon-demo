package demo.demo.domain;

import demo.demo.enums.Gender;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "clients")
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String lastName;
    @Enumerated(EnumType.STRING)
    private Gender gender;
    private String phoneNumber;
    private LocalDate birthDate;
    @Column(columnDefinition = "TEXT")
    private String note;   // napomena
    @Column(nullable = false)
    private boolean active = true;

    public Client(Long id, String name, String lastName, Gender gender, String phoneNumber, LocalDate birthDate, String note) {
        this.id = id;
        this.name = name;
        this.lastName = lastName;
        this.gender = gender;
        this.phoneNumber = phoneNumber;
        this.birthDate = birthDate;
        this.note = note;
    }

    public Client() {}
}
