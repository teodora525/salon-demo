package demo.demo.repository;

import demo.demo.domain.ShiftSwapRequest;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShiftSwapRequestRepository extends JpaRepository<ShiftSwapRequest, Long> {

    @Query("""
      select r from ShiftSwapRequest r
      join fetch r.fromEmployee
      join fetch r.toEmployee
      order by r.date desc
    """)
    List<ShiftSwapRequest> findAllWithEmployees();
}
