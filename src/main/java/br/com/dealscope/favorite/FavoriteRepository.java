package br.com.dealscope.favorite;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface FavoriteRepository extends JpaRepository<Favorite,UUID>{
    List<Favorite> findAllByOrderByCreatedAtDesc();
}
