package br.com.dealscope.integration;

import br.com.dealscope.catalog.CatalogService;
import br.com.dealscope.catalog.ProductRepository;
import jakarta.validation.Validator;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OfferCollectorService {
    private final StoreProviderRegistry registry;
    private final CatalogService catalog;
    private final ProductRepository products;
    private final Validator validator;
    private final ReentrantLock lock=new ReentrantLock();
    private volatile Run lastRun;
    public OfferCollectorService(StoreProviderRegistry registry,CatalogService catalog,ProductRepository products,Validator validator){
        this.registry=registry;this.catalog=catalog;this.products=products;this.validator=validator;
    }
    public record StoreResult(String store,int imported,int skipped,int rejected,String status){}
    public record Run(Instant startedAt,Instant finishedAt,boolean monitoredOnly,String status,List<StoreResult> stores){}
    public record Status(boolean running,List<String> configuredStores,Run lastRun){}
    public Status status(){return new Status(lock.isLocked(),registry.providers().stream().map(StoreProvider::store).toList(),lastRun);}
    public Run collect(boolean monitoredOnly){
        if(!lock.tryLock()) throw new ResponseStatusException(HttpStatus.CONFLICT,"Collection already running");
        Instant start=Instant.now();
        try{
            var active=monitoredOnly?new HashSet<>(products.findActiveMonitorIdentityKeys()):new HashSet<String>();
            var results=new ArrayList<StoreResult>();
            if(monitoredOnly && active.isEmpty())return save(start,true,"NO_ACTIVE_MONITORS",results);
            if(registry.providers().isEmpty())return save(start,monitoredOnly,"NO_CONFIGURED_SOURCES",results);
            for(StoreProvider provider:registry.providers()){
                int imported=0,skipped=0,rejected=0;
                try{
                    for(var observation:provider.fetch()){
                        if(!validator.validate(observation).isEmpty()){rejected++;continue;}
                        if(monitoredOnly&&!active.contains(CatalogService.identityKey(observation.product()))){skipped++;continue;}
                        try{catalog.ingest(observation);imported++;}
                        catch(RuntimeException e){rejected++;}
                    }
                    results.add(new StoreResult(provider.store(),imported,skipped,rejected,rejected==0?"OK":"PARTIAL"));
                }catch(Exception e){
                    results.add(new StoreResult(provider.store(),imported,skipped,rejected,"SOURCE_ERROR"));
                }
            }
            String status=results.stream().allMatch(r->r.status().equals("OK"))?"OK":
                results.stream().allMatch(r->r.status().equals("SOURCE_ERROR"))?"FAILED":"PARTIAL";
            return save(start,monitoredOnly,status,results);
        }finally{lock.unlock();}
    }
    private Run save(Instant start,boolean monitoredOnly,String status,List<StoreResult> results){
        Run run=new Run(start,Instant.now(),monitoredOnly,status,List.copyOf(results));
        lastRun=run;return run;
    }
}
