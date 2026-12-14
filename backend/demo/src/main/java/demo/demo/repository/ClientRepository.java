package demo.demo.repository;

import demo.demo.domain.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ClientRepository extends JpaRepository<Client, UUID> {

    List<Client> findBySalonIdAndActiveTrue(UUID salonId);

    Optional<Client> findByIdAndSalonId(UUID id, UUID salonId);

    Optional<Client> findBySalonIdAndPhoneNumber(UUID salonId, String phoneNumber);

    @Query("SELECT c FROM Client c WHERE c.salonId = :salonId AND (" +
           "LOWER(c.firstName) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "LOWER(c.lastName) LIKE LOWER(CONCAT('%', :q, '%')) OR " +
           "c.phoneNumber LIKE CONCAT('%', :q, '%'))")
    List<Client> searchBySalonId(@Param("salonId") UUID salonId, @Param("q") String query);
}
