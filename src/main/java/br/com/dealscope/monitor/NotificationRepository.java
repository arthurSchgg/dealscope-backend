package br.com.dealscope.monitor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
import org.springframework.data.domain.Pageable;
public interface NotificationRepository extends JpaRepository<Notification,UUID>{
    List<Notification> findAllByOrderByCreatedAtDesc(Pageable pageable);
    List<Notification> findByEmailSentAtIsNullOrderByCreatedAtAsc(Pageable pageable);
    long countByReadAtIsNull();
    void deleteByMonitorId(UUID monitorId);
}
