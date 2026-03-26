package demo.demo.repository;

import demo.demo.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {

    List<Product> findByActiveTrue();

    List<Product> findByActiveFalse();

    Optional<Product> findByCode(String code);

    boolean existsByCode(String code);

    List<Product> findByActiveTrueAndStockQuantityLessThanEqual(int threshold);
}
