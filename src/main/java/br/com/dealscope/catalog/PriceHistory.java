package br.com.dealscope.catalog;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="price_history")
public class PriceHistory {
    @Id public UUID id = UUID.randomUUID();
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="offer_id") public Offer offer;
    @Column(nullable=false,precision=12,scale=2) public BigDecimal price;
    @Column(precision=12,scale=2) public BigDecimal shipping;
    public boolean available;
    @Column(nullable=false) public Instant observedAt;
    protected PriceHistory() {}
    PriceHistory(Offer o) { offer=o; price=o.price; shipping=o.shipping; available=o.available; observedAt=o.checkedAt; }
}
