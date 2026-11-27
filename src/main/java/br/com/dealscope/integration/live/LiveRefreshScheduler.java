package br.com.dealscope.integration.live;
import java.time.*;
import java.util.HashSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@ConditionalOnProperty(name="dealscope.live.refresh-enabled",havingValue="true")
public class LiveRefreshScheduler {
    private static final Logger log=LoggerFactory.getLogger(LiveRefreshScheduler.class);
    private final LiveSearchService live;
    private final ExternalSelectionRepository selections;
    private final SelectionService service;
    public LiveRefreshScheduler(LiveSearchService live,ExternalSelectionRepository selections,SelectionService service){
        this.live=live;this.selections=selections;this.service=service;
    }
    @Scheduled(fixedDelayString="${dealscope.live.refresh-tick-ms:3600000}",initialDelayString="60000")
    public void refresh(){
        var seen=new HashSet<String>();int calls=0;
        for(var s:selections.due(Instant.now().minus(Duration.ofHours(24)),PageRequest.of(0,100))){
            String key=s.provider+"|"+s.remoteId+"|"+s.productId;
            if(!seen.add(key))continue;
            if(calls>=3)break;
            calls++;
            try{service.update(s,live.provider(s.provider).detail(s.remoteId));}
            catch(RuntimeException e){
                service.attempted(s);
                log.warn("External refresh failed for selection {}",s.id);
                if(e instanceof ResponseStatusException ex&&ex.getStatusCode().value()==429)break;
            }
        }
    }
}
