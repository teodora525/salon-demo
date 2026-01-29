package demo.demo.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;


@Getter
@Setter
@Entity
@Table(name = "services")
public class Service {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String code;
    private String name;
    private int duration;
    double price;
    @Column(nullable = false)
    private boolean active = true;

    public Service(Long id, String code, String name, int duration, double price) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.duration = duration;
        this.price = price;
    }

    public Service() {}
}

