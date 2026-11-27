package br.com.dealscope.monitor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface MonitorRepository extends JpaRepository<Monitor,UUID>{
    long countByActiveTrue();
    List<Monitor> findByActiveTrueOrderByCreatedAtDesc(org.springframework.data.domain.Pageable pageable);
    Optional<Monitor> findByProductId(UUID productId);
}
