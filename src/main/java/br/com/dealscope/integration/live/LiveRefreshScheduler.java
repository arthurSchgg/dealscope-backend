package br.com.dealscope.integration.live;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@ConditionalOnProperty(name="dealscope.live.refresh-enabled",havingValue="true")
public class LiveRefreshScheduler {
    private final LiveRefreshService service;
    public LiveRefreshScheduler(LiveRefreshService service){this.service=service;}
    @Scheduled(fixedDelayString="${dealscope.live.refresh-tick-ms:3600000}",initialDelayString="60000")
    public void refresh(){
        try{service.refresh();}
        catch(ResponseStatusException e){if(e.getStatusCode().value()!=409)throw e;}
    }
}
