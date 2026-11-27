package br.com.dealscope.monitor;
import br.com.dealscope.catalog.ProductRepository;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
@Service
@Transactional
public class MonitorService {
    private final MonitorRepository monitors;
    private final NotificationRepository notifications;
    private final ProductRepository products;
    public MonitorService(MonitorRepository m,NotificationRepository n,ProductRepository p){monitors=m;notifications=n;products=p;}
    public record Request(@NotNull UUID productId,@NotBlank @Size(max=100) String groupName,
        @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal targetPrice){}
    public record Update(@NotBlank @Size(max=100) String groupName,
        @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal targetPrice,@NotNull Boolean active){}
    public Monitor create(Request r){
        if(!products.existsById(r.productId())) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found");
        if(monitors.findByProductId(r.productId()).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT,"Already monitored");
        Monitor m=new Monitor(); m.productId=r.productId();m.groupName=r.groupName().strip();m.targetPrice=r.targetPrice();
        return monitors.save(m);
    }
    @Transactional(readOnly=true) public List<Monitor> list(){return monitors.findAll();}
    private Monitor find(UUID id){return monitors.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));}
    public Monitor update(UUID id,Update r){Monitor m=find(id);m.groupName=r.groupName().strip();m.targetPrice=r.targetPrice();m.active=r.active();return m;}
    public void delete(UUID id){Monitor m=find(id);notifications.deleteByMonitorId(id);monitors.delete(m);}
    public void onObservation(UUID productId,String productName,String store,BigDecimal oldPrice,boolean oldAvailable,BigDecimal price,boolean available){
        monitors.findByProductId(productId).filter(m->m.active).ifPresent(m->{
            if(oldPrice!=null && oldPrice.compareTo(price)!=0)
                notifications.save(new Notification(m.id,productName+" | "+store+": preço alterado de R$ "+oldPrice+" para R$ "+price));
            if(available && m.targetPrice!=null && price.compareTo(m.targetPrice)<=0 &&
                (oldPrice==null || !oldAvailable || oldPrice.compareTo(m.targetPrice)>0))
                notifications.save(new Notification(m.id,productName+" | "+store+": preço-alvo atingido (R$ "+price+")"));
        });
    }
    @Transactional(readOnly=true) public List<Notification> alerts(){return notifications.findAllByOrderByCreatedAtDesc(PageRequest.of(0,100));}
    public Notification markRead(UUID id){Notification n=notifications.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(n.readAt==null)n.readAt=Instant.now();return n;}
}
