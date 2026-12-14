package demo.demo.repository;

import demo.demo.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findBySalonIdOrderByCreatedAtAsc(UUID salonId);

    Optional<User> findByIdAndSalonId(UUID id, UUID salonId);
}
