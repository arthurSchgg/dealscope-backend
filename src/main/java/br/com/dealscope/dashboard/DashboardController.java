package br.com.dealscope.dashboard;
import br.com.dealscope.catalog.*;
import br.com.dealscope.catalog.CatalogDtos.ProductView;
import br.com.dealscope.favorite.FavoriteRepository;
import br.com.dealscope.monitor.*;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
    private final ProductRepository products;
    private final OfferRepository offers;
    private final MonitorRepository monitors;
    private final NotificationRepository notifications;
    private final FavoriteRepository favorites;
    private final CatalogService catalog;
    public DashboardController(ProductRepository p,OfferRepository o,MonitorRepository m,NotificationRepository n,
                               FavoriteRepository f,CatalogService c){products=p;offers=o;monitors=m;notifications=n;favorites=f;catalog=c;}
    public record Monitored(Monitor monitor,ProductView product){}
    public record Overview(long products,long offers,long listedOffers,long monitors,long activeMonitors,
                           long favorites,long unreadNotifications,Instant lastObservation,
                           List<Monitored> recentMonitors,List<Notification> recentNotifications){}
    @GetMapping
    @Transactional(readOnly=true)
    public Overview overview(){
        var active=monitors.findByActiveTrueOrderByCreatedAtDesc(PageRequest.of(0,20));
        var views=catalog.getMany(active.stream().map(m->m.productId).toList()).stream()
            .collect(Collectors.toMap(ProductView::id,Function.identity()));
        var recent=active.stream().filter(m->views.containsKey(m.productId)).map(m->new Monitored(m,views.get(m.productId))).toList();
        return new Overview(products.count(),offers.count(),offers.countByAvailableTrue(),monitors.count(),monitors.countByActiveTrue(),
            favorites.count(),notifications.countByReadAtIsNull(),offers.latestObservation(),recent,
            notifications.findAllByOrderByCreatedAtDesc(PageRequest.of(0,10)));
    }
}
