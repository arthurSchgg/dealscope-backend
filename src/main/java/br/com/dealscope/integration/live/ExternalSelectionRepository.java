package br.com.dealscope.integration.live;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import static br.com.dealscope.integration.live.LiveModels.Source;
public interface ExternalSelectionRepository extends JpaRepository<ExternalSelection,UUID>{
    Optional<ExternalSelection> findByProviderAndRemoteIdAndOfferKey(Source provider,String remoteId,String offerKey);
    List<ExternalSelection> findByProviderAndRemoteIdAndProductId(Source provider,String remoteId,UUID productId);
    @Query("select s from ExternalSelection s where s.lastAttemptAt < :cutoff and exists (select m.id from Monitor m where m.productId=s.productId and m.active=true) order by s.lastAttemptAt")
    List<ExternalSelection> due(@Param("cutoff") Instant cutoff,Pageable pageable);
}
