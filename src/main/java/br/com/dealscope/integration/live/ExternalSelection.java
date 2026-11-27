package br.com.dealscope.integration.live;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import static br.com.dealscope.integration.live.LiveModels.Source;
@Entity @Table(name="external_selections")
public class ExternalSelection {
    @Id UUID id=UUID.randomUUID();
    @Column(nullable=false) UUID productId;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=30) Source provider;
    @Column(nullable=false,length=100) String remoteId;
    @Column(nullable=false,length=64) String offerKey;
    @Column(nullable=false) Instant lastAttemptAt=Instant.now();
    protected ExternalSelection(){}
}
