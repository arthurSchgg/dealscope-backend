package br.com.dealscope.integration.live;
import br.com.dealscope.catalog.CatalogDtos.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import static br.com.dealscope.integration.live.LiveModels.*;

@RestController
@RequestMapping("/api/v1/live")
public class LiveSearchController {
    private final LiveSearchService service;
    private final LiveRefreshService refresh;
    public LiveSearchController(LiveSearchService service,LiveRefreshService refresh){this.service=service;this.refresh=refresh;}
    @GetMapping("/refresh/status") public LiveRefreshService.Status refreshStatus(){return refresh.status();}
    @PostMapping("/refresh") public LiveRefreshService.Result refresh(){return refresh.refresh();}
    public record Search(@NotBlank @Size(max=200) String query,boolean exact,
        @Size(max=20) List<@NotBlank @Size(max=100) String> brands,@Size(max=20) List<@NotBlank @Size(max=100) String> stores,
        @DecimalMin("0") BigDecimal minPrice,@DecimalMin("0") BigDecimal maxPrice,@Size(max=2) List<@NotNull Source> sources){}
    public record Confirm(@NotNull @Valid ProductInput product,@NotEmpty @Size(max=30) List<@NotBlank @Size(max=64) String> offerKeys){}
    @GetMapping("/sources") public List<LiveSearchService.SourceStatus> sources(){return service.status();}
    @PostMapping("/search") public SearchResult search(@Valid @RequestBody Search s){
        return service.search(s.query(),s.exact(),orEmpty(s.brands()),orEmpty(s.stores()),s.minPrice(),s.maxPrice(),orEmpty(s.sources()));
    }
    @GetMapping("/products/{source}/{remoteId}") public Preview preview(@PathVariable Source source,@PathVariable String remoteId){return service.preview(source,remoteId);}
    @PostMapping("/previews/{id}/confirm") public ProductView confirm(@PathVariable UUID id,@Valid @RequestBody Confirm r){return service.confirm(id,r.product(),r.offerKeys());}
    private static <T> List<T> orEmpty(List<T> v){return v==null?List.of():v;}
}
