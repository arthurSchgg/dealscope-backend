package br.com.dealscope.integration.live;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import static br.com.dealscope.integration.live.LiveModels.*;
import static br.com.dealscope.integration.live.RemoteParsing.*;

@Component
public class GoogleShoppingProvider implements LiveProvider {
    private static final String ENDPOINT="https://serpapi.com/search.json";
    private final ExternalHttp http;
    private final UsageBudget budget;
    private final String key;
    private final int limit;
    public GoogleShoppingProvider(ExternalHttp http,UsageBudget budget,@Value("${dealscope.live.serpapi-key:}") String key,
        @Value("${dealscope.live.serpapi-monthly-limit:200}") int limit){this.http=http;this.budget=budget;this.key=key;this.limit=limit;}
    public Source source(){return Source.GOOGLE_SHOPPING;}
    public boolean configured(){return !key.isBlank();}
    public int monthlyLimit(){return limit;}
    private JsonNode request(String engine,String name,String value){
        if(!configured())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"SerpApi not configured");
        budget.reserve(source(),limit);
        return http.get(ENDPOINT,Map.of("engine",engine,name,value,"gl","br","hl","pt","api_key",key),null);
    }
    public List<Candidate> search(String query){return parseSearch(request("google_shopping","q",query));}
    static List<Candidate> parseSearch(JsonNode root){
        var results=new LinkedHashMap<String,Candidate>();
        for(JsonNode item:root.path("shopping_results")){
            String id=text(item,"product_id"),title=text(item,"title");
            var price=money(item,"extracted_price");
            if(!validId(id)||title==null||title.isBlank()||price==null||!brl(item,"price")||item.hasNonNull("second_hand_condition"))continue;
            Candidate candidate=new Candidate(Source.GOOGLE_SHOPPING,id,title,text(item,"source"),price,safeUrl(text(item,"thumbnail")),safeUrl(text(item,"product_link")));
            results.merge(id,candidate,(a,b)->a.price().compareTo(b.price())<=0?a:b);
        }
        return results.values().stream().limit(60).toList();
    }
    public Detail detail(String id){
        if(!validId(id))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid product identifier");
        return parseDetail(id,request("google_product","product_id",id));
    }
    static Detail parseDetail(String id,JsonNode root){
        JsonNode product=root.path("product_results");
        String title=text(product,"title");
        if(title==null||title.isBlank())throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Product detail unavailable");
        var quotes=new LinkedHashMap<String,Quote>();
        for(JsonNode item:product.path("stores")){
            String store=text(item,"name"),link=safeUrl(text(item,"link"));
            var price=money(item,"extracted_price");
            if(store==null||store.isBlank()||store.length()>100||link==null||price==null||!brl(item,"price")||item.hasNonNull("condition"))continue;
            String offerKey=canonicalOfferKey(store,link);
            var shipping=money(item,"shipping_extracted");
            String shippingText=text(item,"shipping");
            if(shipping!=null&&shipping.signum()!=0&&(shippingText==null||!shippingText.contains("R$")))shipping=null;
            if(shipping==null&&shippingText!=null&&shippingText.matches("(?iu)^(grátis|frete grátis|gratuito|free)$"))shipping=java.math.BigDecimal.ZERO;
            quotes.putIfAbsent(offerKey,new Quote(offerKey,store,text(item,"title"),price,shipping,link,"UNKNOWN"));
        }
        String image=null;
        JsonNode first=product.path("thumbnails").path(0);
        if(first.isTextual())image=safeUrl(first.asText());
        return new Detail(Source.GOOGLE_SHOPPING,id,title,text(product,"brand"),image,List.copyOf(quotes.values()),Instant.now());
    }
}
