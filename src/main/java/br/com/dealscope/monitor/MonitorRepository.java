package br.com.dealscope.monitor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface MonitorRepository extends JpaRepository<Monitor,UUID>{
    Optional<Monitor> findByProductId(UUID productId);
}
