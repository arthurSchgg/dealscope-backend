package br.com.dealscope.favorite;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="favorites")
public class Favorite {
    @Id public UUID productId;
    @Column(nullable=false) public Instant createdAt=Instant.now();
    protected Favorite(){}
    Favorite(UUID productId){this.productId=productId;}
}
