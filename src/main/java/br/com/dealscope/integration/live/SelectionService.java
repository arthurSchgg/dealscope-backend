package br.com.dealscope.integration.live;
import br.com.dealscope.catalog.CatalogService;
import br.com.dealscope.catalog.CatalogDtos.*;
import jakarta.validation.Validator;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import static br.com.dealscope.integration.live.LiveModels.*;

@Service
public class SelectionService {
    private final ExternalSelectionRepository selections;
    private final CatalogService catalog;
    private final Validator validator;
    public SelectionService(ExternalSelectionRepository selections,CatalogService catalog,Validator validator){
        this.selections=selections;this.catalog=catalog;this.validator=validator;
    }
    private Observation observation(ProductInput product,Detail detail,Quote quote){
        String id="live:"+detail.source().name()+":"+RemoteParsing.key(detail.remoteId()+"|"+quote.key());
        var observation=new Observation(product,quote.store(),id,quote.url(),quote.price(),quote.shipping(),!"UNAVAILABLE".equals(quote.stockStatus()));
        if(!validator.validate(observation).isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid selected offer");
        return observation;
    }
    @Transactional
    public ProductView confirm(Detail detail,ProductInput product,List<String> offerKeys){
        var selected=new LinkedHashSet<>(offerKeys);
        if(selected.isEmpty())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Select at least one offer");
        if(detail.offers().stream().filter(q->selected.contains(q.key())).count()!=selected.size())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Offer not present in preview");
        ProductView result=null;
        for(Quote quote:detail.offers()){
            if(!selected.contains(quote.key()))continue;
            if("UNAVAILABLE".equals(quote.stockStatus()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Offer is no longer listed");
            result=catalog.ingest(observation(product,detail,quote));
            var s=selections.findByProviderAndRemoteIdAndOfferKey(detail.source(),detail.remoteId(),quote.key()).orElseGet(ExternalSelection::new);
            if(s.productId!=null&&!s.productId.equals(result.id()))throw new ResponseStatusException(HttpStatus.CONFLICT,"Offer already linked to another product");
            s.productId=result.id();s.provider=detail.source();s.remoteId=detail.remoteId();s.offerKey=quote.key();s.lastAttemptAt=Instant.now();selections.save(s);
        }
        return result;
    }
    @Transactional
    public int update(ExternalSelection input,Detail detail){
        ExternalSelection first=selections.findById(input.id).orElseThrow();
        var siblings=selections.findByProviderAndRemoteIdAndProductId(first.provider,first.remoteId,first.productId);
        ProductView p=catalog.get(first.productId);
        ProductInput product=new ProductInput(p.name(),p.brand(),p.model(),p.category(),p.variant(),p.imageUrl(),p.specifications());
        int updated=0;
        for(var s:siblings){
            var quote=detail.offers().stream().filter(q->q.key().equals(s.offerKey)).findFirst();
            // Missing offers are left stale; never invent stock or a new price.
            if(quote.isPresent()){catalog.ingest(observation(product,detail,quote.get()));updated++;}
            s.lastAttemptAt=Instant.now();
        }
        return updated;
    }
    @Transactional public void attempted(ExternalSelection input){
        selections.findByProviderAndRemoteIdAndProductId(input.provider,input.remoteId,input.productId)
            .forEach(s->s.lastAttemptAt=Instant.now());
    }
}
