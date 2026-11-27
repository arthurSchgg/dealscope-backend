package br.com.dealscope.integration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@ConditionalOnProperty(name="dealscope.integration.scheduler-enabled",havingValue="true")
public class CollectionScheduler {
    private final OfferCollectorService collector;
    public CollectionScheduler(OfferCollectorService collector){this.collector=collector;}
    @Scheduled(fixedDelayString="${dealscope.integration.interval-ms:3600000}",initialDelayString="${dealscope.integration.initial-delay-ms:60000}")
    public void refresh(){
        try{collector.collect(true);}
        catch(ResponseStatusException e){if(e.getStatusCode().value()!=409)throw e;}
    }
}
