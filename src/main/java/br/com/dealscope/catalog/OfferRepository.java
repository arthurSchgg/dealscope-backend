package br.com.dealscope.catalog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface OfferRepository extends JpaRepository<Offer,UUID> {
    Optional<Offer> findByStoreAndExternalId(String store,String externalId);
    List<Offer> findByProduct_Id(UUID id);
}
