package demo.demo.domain;

import demo.demo.enums.EmployeeRole;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "employees", indexes = {
    @Index(name = "idx_employee_active", columnList = "active"),
    @Index(name = "idx_employee_phone", columnList = "phone_number")
})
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
    
    @OneToMany(mappedBy = "employee", cascade = CascadeType.ALL, orphanRemoval = true)
    private java.util.List<EmployeeVacation> vacations = new java.util.ArrayList<>();
    
    @Column(nullable = false)
    private boolean active = true;

    public Employee(Long id, String name, String lastName, String phoneNumber, EmployeeRole role, LocalDate slava) {
        this.id = id;
        this.name = name;
        this.lastName = lastName;
        this.phoneNumber = phoneNumber;
        this.role = role;
        this.slava = slava;
    }

    public Employee() {}
}
