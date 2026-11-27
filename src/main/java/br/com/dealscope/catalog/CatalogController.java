package br.com.dealscope.catalog;
import static br.com.dealscope.catalog.CatalogDtos.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1")
public class CatalogController {
    private final CatalogService service;
    public CatalogController(CatalogService s){service=s;}
    public record Search(@Size(max=200) String query,boolean exact,@Size(max=100) String category,
        @Size(max=30) List<@NotBlank String> brands,@Size(max=30) List<@NotBlank String> stores,
        @DecimalMin("0") BigDecimal minPrice,@DecimalMin("0") BigDecimal maxPrice,
        @Size(max=40) Map<@NotBlank String,@NotBlank String> specifications,@Min(1) @Max(100) Integer limit){}
    @PostMapping("/products/search") public List<ProductView> search(@Valid @RequestBody Search s){
        return service.search(s.query(),s.exact(),s.category(),s.brands()==null?List.of():s.brands(),s.stores()==null?List.of():s.stores(),
            s.minPrice(),s.maxPrice(),s.specifications()==null?Map.of():s.specifications(),s.limit()==null?50:s.limit());
    }
    @GetMapping("/products/{id}") public ProductView get(@PathVariable UUID id){return service.get(id);}
    @GetMapping("/products/{id}/history") public List<HistoryView> history(@PathVariable UUID id){return service.history(id);}
    @PostMapping("/observations") @ResponseStatus(HttpStatus.CREATED) public ProductView ingest(@Valid @RequestBody Observation r){return service.ingest(r);}
}
