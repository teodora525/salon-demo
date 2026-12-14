package demo.demo.repository;

import demo.demo.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {

    List<Product> findBySalonIdAndActiveTrue(UUID salonId);

    List<Product> findBySalonIdAndActiveFalse(UUID salonId);

    Optional<Product> findByIdAndSalonId(UUID id, UUID salonId);

    Optional<Product> findBySalonIdAndCode(UUID salonId, String code);

    boolean existsBySalonIdAndCode(UUID salonId, String code);

    List<Product> findBySalonIdAndActiveTrueAndStockQuantityLessThanEqual(UUID salonId, int threshold);
}
