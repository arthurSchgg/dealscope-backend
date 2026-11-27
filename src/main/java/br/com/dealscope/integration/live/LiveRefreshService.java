package br.com.dealscope.integration.live;

import java.time.*;
import java.util.HashSet;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/** One refresh at a time in the single-instance personal workspace. */
@Service
public class LiveRefreshService {
    private static final Logger log=LoggerFactory.getLogger(LiveRefreshService.class);
    private final LiveSearchService live;
    private final ExternalSelectionRepository selections;
    private final SelectionService service;
    private final ReentrantLock lock=new ReentrantLock();
    private volatile Result lastRun;
    public record Result(String status,int attempted,int updated,int failed,Instant finishedAt){}
    public record Status(boolean running,Result lastRun){}
    public LiveRefreshService(LiveSearchService live,ExternalSelectionRepository selections,SelectionService service){
        this.live=live;this.selections=selections;this.service=service;
    }
    public Status status(){return new Status(lock.isLocked(),lastRun);}
    public Result refresh(){
        if(!lock.tryLock())throw new ResponseStatusException(HttpStatus.CONFLICT,"Refresh already running");
        try{
            var seen=new HashSet<String>();int calls=0,updated=0,failed=0;boolean quota=false;
            for(var s:selections.due(Instant.now().minus(Duration.ofHours(24)),PageRequest.of(0,100))){
                String key=s.provider+"|"+s.remoteId+"|"+s.productId;
                if(!seen.add(key))continue;
                if(calls>=3)break;
                calls++;
                try{updated+=service.update(s,live.provider(s.provider).detail(s.remoteId));}
                catch(RuntimeException e){
                    service.attempted(s);failed++;
                    log.warn("External refresh failed for selection {}",s.id);
                    if(e instanceof ResponseStatusException ex&&ex.getStatusCode().value()==429){quota=true;break;}
                }
            }
            String status=quota?"QUOTA_REACHED":calls==0?"NO_DUE_PRODUCTS":failed==calls?"FAILED":failed>0?"PARTIAL":"OK";
            Result result=new Result(status,calls,updated,failed,Instant.now());
            lastRun=result;return result;
        }finally{lock.unlock();}
    }
}
