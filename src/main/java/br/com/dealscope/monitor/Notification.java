package br.com.dealscope.monitor;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="notifications")
public class Notification {
    @Id public UUID id=UUID.randomUUID();
    @Column(nullable=false) public UUID monitorId;
    @Column(nullable=false,length=500) public String message;
    @Column(nullable=false) public Instant createdAt=Instant.now();
    public Instant readAt;
    public Instant emailSentAt;
    protected Notification(){}
    Notification(UUID id,String message){this.monitorId=id;this.message=message;}
}
