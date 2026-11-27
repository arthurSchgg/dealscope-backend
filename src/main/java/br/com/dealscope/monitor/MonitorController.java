package br.com.dealscope.monitor;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1")
public class MonitorController {
    private final MonitorService service;
    public MonitorController(MonitorService service){this.service=service;}
    @GetMapping("/monitors") public List<Monitor> list(){return service.list();}
    @PostMapping("/monitors") @ResponseStatus(HttpStatus.CREATED) public Monitor create(@Valid @RequestBody MonitorService.Request r){return service.create(r);}
    @PutMapping("/monitors/{id}") public Monitor update(@PathVariable UUID id,@Valid @RequestBody MonitorService.Update r){return service.update(id,r);}
    @DeleteMapping("/monitors/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable UUID id){service.delete(id);}
    @GetMapping("/notifications") public List<Notification> alerts(){return service.alerts();}
    @PatchMapping("/notifications/{id}/read") public Notification read(@PathVariable UUID id){return service.markRead(id);}
}
