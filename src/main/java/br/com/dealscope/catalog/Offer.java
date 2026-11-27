package br.com.dealscope.catalog;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="offers",uniqueConstraints=@UniqueConstraint(columnNames={"store","external_id"}))
public class Offer {
    @Id public UUID id = UUID.randomUUID();
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id") public Product product;
    @Column(nullable=false,length=100) public String store;
    @Column(nullable=false,length=160) public String externalId;
    @Column(nullable=false,length=1000) public String url;
    @Column(nullable=false,precision=12,scale=2) public BigDecimal price;
    @Column(precision=12,scale=2) public BigDecimal shipping;
    public boolean available;
    @Column(nullable=false) public Instant checkedAt;
    public UUID getId() { return id; }
    protected Offer() {}
}
