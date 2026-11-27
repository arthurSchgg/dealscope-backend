package br.com.dealscope.monitor;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1")
public class MonitorController {
    private final MonitorService service;
    private final br.com.dealscope.catalog.CatalogService catalog;
    public MonitorController(MonitorService service,br.com.dealscope.catalog.CatalogService catalog){this.service=service;this.catalog=catalog;}
    public record Entry(Monitor monitor,br.com.dealscope.catalog.CatalogDtos.ProductView product){}
    @GetMapping("/monitors/details") @org.springframework.transaction.annotation.Transactional(readOnly=true)
    public List<Entry> details(){
        var rows=service.list();
        var byId=catalog.getMany(rows.stream().map(m->m.productId).toList()).stream().collect(java.util.stream.Collectors.toMap(br.com.dealscope.catalog.CatalogDtos.ProductView::id,java.util.function.Function.identity()));
        return rows.stream().filter(m->byId.containsKey(m.productId)).map(m->new Entry(m,byId.get(m.productId))).toList();
    }
    @GetMapping("/monitors") public List<Monitor> list(){return service.list();}
    @PostMapping("/monitors") @ResponseStatus(HttpStatus.CREATED) public Monitor create(@Valid @RequestBody MonitorService.Request r){return service.create(r);}
    @PutMapping("/monitors/{id}") public Monitor update(@PathVariable UUID id,@Valid @RequestBody MonitorService.Update r){return service.update(id,r);}
    @DeleteMapping("/monitors/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable UUID id){service.delete(id);}
    @GetMapping("/notifications") public List<Notification> alerts(){return service.alerts();}
    @PatchMapping("/notifications/{id}/read") public Notification read(@PathVariable UUID id){return service.markRead(id);}
}
