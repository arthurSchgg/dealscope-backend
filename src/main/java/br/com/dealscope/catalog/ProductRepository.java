package br.com.dealscope.catalog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ProductRepository extends JpaRepository<Product,UUID> {
    Optional<Product> findByIdentityKey(String identityKey);
}
