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
public class MercadoLivreProvider implements LiveProvider {
    private static final String BASE="https://api.mercadolibre.com";
    private final ExternalHttp http;
    private final UsageBudget budget;
    private final String token;
    private final int limit;
    public MercadoLivreProvider(ExternalHttp http,UsageBudget budget,@Value("${dealscope.live.ml-access-token:}") String token,
        @Value("${dealscope.live.ml-monthly-limit:200}") int limit){this.http=http;this.budget=budget;this.token=token;this.limit=limit;}
    public Source source(){return Source.MERCADO_LIVRE;}
    public boolean configured(){return !token.isBlank();}
    public int monthlyLimit(){return limit;}
    private JsonNode request(String path,Map<String,String> params){
        if(!configured())throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Mercado Livre not configured");
        budget.reserve(source(),limit);
        return http.get(BASE+path,params,token);
    }
    private static boolean itemId(String id){return id!=null&&id.matches("MLB[0-9]{1,30}");}
    public List<Candidate> search(String query){
        JsonNode root=request("/sites/MLB/search",Map.of("q",query,"limit","30"));
        List<Candidate> candidates=new ArrayList<>();
        for(JsonNode item:root.path("results")){
            String id=text(item,"id"),title=text(item,"title");
            var price=money(item,"price");
            if(!itemId(id)||title==null||price==null||!"BRL".equals(text(item,"currency_id"))||!"new".equals(text(item,"condition")))continue;
            candidates.add(new Candidate(source(),id,title,"Mercado Livre",price,safeUrl(text(item,"thumbnail")),safeUrl(text(item,"permalink"))));
        }
        return List.copyOf(candidates);
    }
    public Detail detail(String id){
        if(!itemId(id))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid Mercado Livre item");
        JsonNode item=request("/items/"+id,Map.of());
        String title=text(item,"title"),link=safeUrl(text(item,"permalink")),brand=null;
        var price=money(item,"price");
        if(!id.equals(text(item,"id"))||title==null||link==null||price==null||!"BRL".equals(text(item,"currency_id"))||!"new".equals(text(item,"condition")))
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Item detail unavailable");
        for(JsonNode attr:item.path("attributes"))if("BRAND".equals(text(attr,"id")))brand=text(attr,"value_name");
        // Multi-variant listings can advertise a different price than the selected variant.
        if(item.path("variations").isArray()&&!item.path("variations").isEmpty())
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"Select a listing without unresolved variants");
        String status="active".equals(text(item,"status"))?"LISTED":"UNAVAILABLE";
        var quote=new Quote(key(id),"Mercado Livre",title,price,null,link,status);
        return new Detail(source(),id,title,brand,safeUrl(text(item,"secure_thumbnail")),List.of(quote),Instant.now());
    }
}
