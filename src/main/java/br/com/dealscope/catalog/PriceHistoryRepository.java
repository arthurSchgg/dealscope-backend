package br.com.dealscope.catalog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
import org.springframework.data.domain.Pageable;
public interface PriceHistoryRepository extends JpaRepository<PriceHistory,UUID> {
    List<PriceHistory> findByOffer_Product_IdOrderByObservedAtDesc(UUID id, Pageable pageable);
}
