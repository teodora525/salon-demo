package demo.demo.domain;

import demo.demo.enums.EmployeeRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "employees")
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String lastName;
    @Column(nullable = false, length = 20)
    private String phoneNumber;
    @Enumerated(EnumType.STRING)
    private EmployeeRole role;
    private LocalDate slava;
    private LocalDate vacation;  // datum kada kreće na godišnji (za sad 1 dan)
    @Column(nullable = false)
    private boolean active = true;


    public Employee(Long id, String name, String lastName, String phoneNumber, EmployeeRole role, LocalDate slava, LocalDate vacation) {
        this.id = id;
        this.name = name;
        this.lastName = lastName;
        this.phoneNumber = phoneNumber;
        this.role = role;
        this.slava = slava;
        this.vacation = vacation;
    }

    public Employee() {}
}
