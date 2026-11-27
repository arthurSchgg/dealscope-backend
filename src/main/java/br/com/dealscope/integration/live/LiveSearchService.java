package br.com.dealscope.integration.live;
import br.com.dealscope.catalog.CatalogDtos.ProductInput;
import br.com.dealscope.catalog.CatalogDtos.ProductView;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.*;
import java.text.Normalizer;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import static br.com.dealscope.integration.live.LiveModels.*;

@Service
public class LiveSearchService {
    private final Map<Source,LiveProvider> providers=new EnumMap<>(Source.class);
    private final SelectionService selections;
    private final Validator validator;
    private final UsageBudget budget;
    private final Map<String,Cached> cache=new LinkedHashMap<>();
    private final Map<UUID,Preview> previews=new LinkedHashMap<>();
    private record Cached(List<Candidate> items,Instant expiresAt){}
    public record SourceStatus(Source source,boolean configured,int monthlyLimit,int used){}
    public LiveSearchService(List<LiveProvider> providers,SelectionService selections,Validator validator,UsageBudget budget){
        providers.forEach(p->this.providers.put(p.source(),p));this.selections=selections;this.validator=validator;this.budget=budget;
    }
    LiveProvider provider(Source source){
        LiveProvider p=providers.get(source);
        if(p==null||!p.configured())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Provider not configured");
        return p;
    }
    public List<SourceStatus> status(){return providers.values().stream().map(p->new SourceStatus(p.source(),p.configured(),p.monthlyLimit(),budget.used(p.source()))).toList();}
    private static String norm(String s){return Normalizer.normalize(s==null?"":s,Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).strip();}
    static boolean matches(String title,String query,boolean exact){
        String text=norm(title),q=norm(query);
        if(exact)return (" "+text.replaceAll("[^a-z0-9]+"," ")+" ").contains(" "+q.replaceAll("[^a-z0-9]+"," ")+" ");
        return Arrays.stream(q.split("\\s+")).allMatch(text::contains);
    }
    public synchronized SearchResult search(String query,boolean exact,List<String> brands,List<String> stores,BigDecimal min,BigDecimal max,List<Source> sources){
        if(min!=null&&max!=null&&min.compareTo(max)>0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid price range");
        List<Candidate> out=new ArrayList<>();List<String> warnings=new ArrayList<>();
        Collection<Source> requested=sources.isEmpty()?providers.keySet():new LinkedHashSet<>(sources);
        for(Source source:requested){
            LiveProvider p=providers.get(source);
            if(p==null||!p.configured()){warnings.add(source+": NOT_CONFIGURED");continue;}
            try{
                String key=source.name()+"|"+norm(query);
                Cached cached=cache.get(key);
                if(cached==null||cached.expiresAt().isBefore(Instant.now())){
                    cached=new Cached(p.search(query),Instant.now().plus(Duration.ofMinutes(30)));
                    cache.put(key,cached);
                    while(cache.size()>100)cache.remove(cache.keySet().iterator().next());
                }
                for(Candidate c:cached.items()){
                    if(!matches(c.title(),query,exact))continue;
                    if(!brands.isEmpty()&&brands.stream().noneMatch(b->matches(c.title(),b,true)))continue;
                    if(!stores.isEmpty()&&stores.stream().noneMatch(s->norm(s).equals(norm(c.store()))))continue;
                    if(min!=null&&c.price().compareTo(min)<0||max!=null&&c.price().compareTo(max)>0)continue;
                    out.add(c);
                }
            }catch(ResponseStatusException e){warnings.add(source+": HTTP_"+e.getStatusCode().value());}
        }
        out.sort(Comparator.comparing(Candidate::price));
        return new SearchResult(out.stream().limit(100).toList(),List.copyOf(warnings));
    }
    public synchronized Preview preview(Source source,String remoteId){
        Instant now=Instant.now();
        previews.values().removeIf(p->p.expiresAt().isBefore(now));
        var existing=previews.values().stream().filter(p->p.product().source()==source&&p.product().remoteId().equals(remoteId)).findFirst();
        if(existing.isPresent())return existing.get();
        Detail detail=provider(source).detail(remoteId);
        Preview preview=new Preview(UUID.randomUUID(),detail,Instant.now().plus(Duration.ofMinutes(15)));
        previews.put(preview.previewId(),preview);
        while(previews.size()>100)previews.remove(previews.keySet().iterator().next());
        return preview;
    }
    public synchronized ProductView confirm(UUID id,ProductInput product,List<String> offerKeys){
        Preview preview=previews.get(id);
        if(preview==null||preview.expiresAt().isBefore(Instant.now()))throw new ResponseStatusException(HttpStatus.GONE,"Preview expired");
        if(!validator.validate(product).isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid product");
        return selections.confirm(preview.product(),product,offerKeys);
    }
}
