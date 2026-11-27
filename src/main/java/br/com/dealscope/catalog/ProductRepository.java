package br.com.dealscope.catalog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ProductRepository extends JpaRepository<Product,UUID> {
    @org.springframework.data.jpa.repository.Query("select p.identityKey from Product p where p.id in (select m.productId from Monitor m where m.active = true)")
    List<String> findActiveMonitorIdentityKeys();
    Optional<Product> findByIdentityKey(String identityKey);
}
