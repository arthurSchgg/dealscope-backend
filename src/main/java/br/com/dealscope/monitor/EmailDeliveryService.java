package br.com.dealscope.monitor;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmailDeliveryService {
    private final NotificationRepository repository;
    public EmailDeliveryService(NotificationRepository repository){this.repository=repository;}
    public record Pending(UUID id,String message,Instant createdAt){}
    @Transactional(readOnly=true)
    public List<Pending> pending(){
        return repository.findByEmailSentAtIsNullOrderByCreatedAtAsc(PageRequest.of(0,50)).stream()
            .map(n->new Pending(n.id,n.message,n.createdAt)).toList();
    }
    @Transactional
    public void markSent(List<UUID> ids){
        Instant sent=Instant.now();
        repository.findAllById(ids).forEach(n->{if(n.emailSentAt==null)n.emailSentAt=sent;});
    }
}
