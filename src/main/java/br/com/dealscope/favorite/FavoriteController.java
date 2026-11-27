package br.com.dealscope.favorite;
import br.com.dealscope.catalog.CatalogDtos.ProductView;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/favorites")
public class FavoriteController {
    private final FavoriteService service;
    public FavoriteController(FavoriteService service){this.service=service;}
    @GetMapping public List<ProductView> list(){return service.list();}
    @PutMapping("/{productId}") public ProductView add(@PathVariable UUID productId){return service.add(productId);}
    @DeleteMapping("/{productId}") @ResponseStatus(HttpStatus.NO_CONTENT) public void remove(@PathVariable UUID productId){service.remove(productId);}
}
