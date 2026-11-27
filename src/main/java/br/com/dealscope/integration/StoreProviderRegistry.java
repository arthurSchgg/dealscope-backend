package br.com.dealscope.integration;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import org.springframework.stereotype.Component;

@Component
public class StoreProviderRegistry {
    private final List<StoreProvider> providers;
    public StoreProviderRegistry(IntegrationProperties properties,ObjectMapper mapper){
        var stores=new HashSet<String>();
        providers=properties.getFeeds().stream()
            .filter(f->f.getUrl()!=null&&!f.getUrl().isBlank())
            .map(f->(StoreProvider)new JsonFeedProvider(f.getStore(),f.getUrl(),f.getToken(),mapper))
            .peek(p->{if(!stores.add(p.store().toLowerCase(Locale.ROOT))) throw new IllegalArgumentException("Duplicate feed store");})
            .toList();
    }
    public List<StoreProvider> providers(){return providers;}
}
