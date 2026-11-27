package br.com.dealscope.catalog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface OfferRepository extends JpaRepository<Offer,UUID> {
    Optional<Offer> findByStoreAndExternalId(String store,String externalId);
    List<Offer> findByProduct_Id(UUID id);
    @org.springframework.data.jpa.repository.Query("""
        select o from Offer o join fetch o.product p
        where o.available=true and (:min is null or o.price>=:min) and (:max is null or o.price<=:max)
        """)
    List<Offer> eligible(@org.springframework.data.repository.query.Param("min") java.math.BigDecimal min,
                         @org.springframework.data.repository.query.Param("max") java.math.BigDecimal max);
    @org.springframework.data.jpa.repository.Query("select o from Offer o join fetch o.product p where p.id in :ids")
    List<Offer> forProducts(@org.springframework.data.repository.query.Param("ids") Collection<UUID> ids);
    long countByAvailableTrue();
    @org.springframework.data.jpa.repository.Query("select max(o.checkedAt) from Offer o")
    java.time.Instant latestObservation();
}
