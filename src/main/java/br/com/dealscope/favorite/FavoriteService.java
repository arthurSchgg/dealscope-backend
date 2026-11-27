package br.com.dealscope.favorite;
import br.com.dealscope.catalog.CatalogService;
import br.com.dealscope.catalog.CatalogDtos.ProductView;
import br.com.dealscope.catalog.ProductRepository;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
@Service
@Transactional
public class FavoriteService {
    private final FavoriteRepository favorites;
    private final ProductRepository products;
    private final CatalogService catalog;
    public FavoriteService(FavoriteRepository favorites,ProductRepository products,CatalogService catalog){this.favorites=favorites;this.products=products;this.catalog=catalog;}
    @Transactional(readOnly=true)
    public List<ProductView> list(){var rows=favorites.findAllByOrderByCreatedAtDesc();
        var byId=catalog.getMany(rows.stream().map(f->f.productId).toList()).stream().collect(java.util.stream.Collectors.toMap(ProductView::id,java.util.function.Function.identity()));
        return rows.stream().map(f->byId.get(f.productId)).filter(java.util.Objects::nonNull).toList();}
    public ProductView add(UUID id){
        if(!products.existsById(id))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Product not found");
        if(!favorites.existsById(id))favorites.save(new Favorite(id));
        return catalog.get(id);
    }
    public void remove(UUID id){favorites.deleteById(id);}
}
