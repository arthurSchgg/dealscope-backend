package br.com.dealscope.catalog;
import static br.com.dealscope.catalog.CatalogDtos.*;
import br.com.dealscope.monitor.MonitorService;
import java.math.BigDecimal;
import java.net.URI;
import java.text.Normalizer;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
@Service
@Transactional
public class CatalogService {
    private final ProductRepository products;
    private final OfferRepository offers;
    private final PriceHistoryRepository history;
    private final MonitorService monitors;
    public CatalogService(ProductRepository p,OfferRepository o,PriceHistoryRepository h,MonitorService m){products=p;offers=o;history=h;monitors=m;}
    static String norm(String s){return Normalizer.normalize(s==null?"":s,Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).strip().replaceAll("\\s+"," ");}
    private static String checkedUrl(String s){
        if(s==null || s.isBlank())return null;
        try {URI u=URI.create(s);if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null)throw new IllegalArgumentException();return s;}
        catch(IllegalArgumentException e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Use a valid HTTPS URL");}
    }
    public static String identityKey(ProductInput in){
        return norm(in.brand())+"|"+norm(in.model())+"|"+norm(in.variant());
    }
    public ProductView ingest(Observation r){
        ProductInput in=r.product();
        String key=identityKey(in);
        if(key.length()>400)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Identity too long");
        Product p=products.findByIdentityKey(key).orElseGet(Product::new);
        p.name=in.name().strip();p.brand=in.brand().strip();p.model=in.model().strip();p.category=in.category().strip();
        p.variant=in.variant().strip();p.identityKey=key;p.imageUrl=checkedUrl(in.imageUrl());
        p.specifications.clear();
        for (var entry : in.specifications().entrySet()) p.specifications.put(norm(entry.getKey()),entry.getValue().strip());
        p=products.save(p);
        String store=norm(r.store());
        Offer o=offers.findByStoreAndExternalId(store,r.externalId().strip()).orElseGet(Offer::new);
        if(o.product!=null && !o.product.getId().equals(p.id))throw new ResponseStatusException(HttpStatus.CONFLICT,"Offer already belongs to another product");
        BigDecimal before=o.price; boolean previousAvailable=o.available;
        boolean changed=before==null||before.compareTo(r.price())!=0||!samePrice(o.shipping,r.shipping())||o.available!=r.available();
        o.product=p;o.store=store;o.externalId=r.externalId().strip();o.url=checkedUrl(r.url());o.price=r.price();o.shipping=r.shipping();
        o.available=r.available();o.checkedAt=Instant.now();o=offers.save(o);
        if(changed)history.save(new PriceHistory(o));
        monitors.onObservation(p.id,p.name,store,before,previousAvailable,o.price,o.available);
        return view(p,offers.findByProduct_Id(p.id));
    }
    @Transactional(readOnly=true)
    public List<ProductView> search(String q,boolean exact,String category,List<String> brands,List<String> stores,
            BigDecimal min,BigDecimal max,Map<String,String> specs,int limit){
        if(min!=null && max!=null && min.compareTo(max)>0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid price range");
        String query=norm(q);
        return products.findAll().stream().filter(p->{
            String text=norm(p.name+" "+p.brand+" "+p.model+" "+p.category+" "+p.variant+" "+p.specifications.values());
            boolean match=query.isEmpty() || (exact?(norm(p.name).equals(query)||norm(p.brand+" "+p.model).equals(query)||norm(p.model).equals(query)):
                Arrays.stream(query.split(" ")).allMatch(text::contains));
            return match && (category==null||norm(p.category).equals(norm(category)))
                && (brands.isEmpty()||brands.stream().anyMatch(b->norm(p.brand).equals(norm(b))))
                && specs.entrySet().stream().allMatch(s->norm(p.specifications.get(norm(s.getKey()))).equals(norm(s.getValue())));
        }).map(p->{
            List<Offer> matched=offers.findByProduct_Id(p.id).stream().filter(o->o.available
                && (stores.isEmpty()||stores.stream().anyMatch(s->o.store.equals(norm(s))))
                && (min==null||o.price.compareTo(min)>=0)&&(max==null||o.price.compareTo(max)<=0)).toList();
            return view(p,matched);
        }).filter(v->!v.offers().isEmpty()).sorted(Comparator.comparing(ProductView::lowestPrice)).limit(limit).toList();
    }
    @Transactional(readOnly=true) public ProductView get(UUID id){Product p=products.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));return view(p,offers.findByProduct_Id(id));}
    @Transactional(readOnly=true) public List<HistoryView> history(UUID id){
        if(!products.existsById(id))throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return history.findByOffer_Product_IdOrderByObservedAtDesc(id,PageRequest.of(0,500)).stream()
            .map(h->new HistoryView(h.offer.getId(),h.price,h.shipping,h.available,h.observedAt)).toList();
    }
    private static boolean samePrice(BigDecimal a, BigDecimal b){return a==null?b==null:b!=null&&a.compareTo(b)==0;}
    private ProductView view(Product p,List<Offer> list){
        var sorted=list.stream().sorted(Comparator.comparing((Offer o)->!o.available).thenComparing(o->o.price))
            .map(o->new OfferView(o.id,o.store,o.url,o.price,o.shipping,o.shipping==null?null:o.price.add(o.shipping),o.available,o.checkedAt,o.externalId.startsWith("live:")?(o.available?"UNKNOWN":"UNAVAILABLE"):(o.available?"REPORTED_AVAILABLE":"UNAVAILABLE"))).toList();
        BigDecimal lowest=sorted.stream().filter(OfferView::available).map(OfferView::price).min(BigDecimal::compareTo).orElse(null);
        return new ProductView(p.id,p.name,p.brand,p.model,p.category,p.variant,p.imageUrl,Map.copyOf(p.specifications),lowest,sorted);
    }
}
