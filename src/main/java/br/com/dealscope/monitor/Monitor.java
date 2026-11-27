package br.com.dealscope.monitor;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="monitors")
public class Monitor {
    @Id public UUID id=UUID.randomUUID();
    @Column(nullable=false,unique=true) public UUID productId;
    @Column(nullable=false,length=100) public String groupName;
    @Column(precision=12,scale=2) public BigDecimal targetPrice;
    public boolean active=true;
    @Column(nullable=false) public Instant createdAt=Instant.now();
    protected Monitor(){}
}
