package demo.demo.repository;
import demo.demo.domain.Client;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClientRepository extends JpaRepository<Client, Long> {
    boolean existsByPhoneNumber(String phoneNumber);

    List<Client> findAllByActiveTrue();
    List<Client> findAllByActiveFalse();
}