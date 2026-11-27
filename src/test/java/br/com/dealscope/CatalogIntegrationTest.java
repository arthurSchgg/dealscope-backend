package br.com.dealscope;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import br.com.dealscope.catalog.*;
import br.com.dealscope.monitor.MonitorService;
import java.math.BigDecimal;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
@SpringBootTest(properties={
 "spring.datasource.url=jdbc:h2:mem:dealscope;DB_CLOSE_DELAY=-1",
 "spring.datasource.username=sa","spring.datasource.password=",
 "spring.flyway.enabled=false","spring.jpa.hibernate.ddl-auto=create-drop",
 "dealscope.api-token=test-token-at-least-thirty-two-characters"
})
@Transactional
class CatalogIntegrationTest {
    @Autowired CatalogService catalog;
    @Autowired MonitorService monitors;
    private CatalogDtos.Observation observation(String store,String price){
        return new CatalogDtos.Observation(new CatalogDtos.ProductInput("Havit M4","Havit","M4","mouse","black",null,
            Map.of("wireless","true")),store,"sku1","https://example.com/product",new BigDecimal(price),null,true);
    }
    @Test void groupsOffersAndAlertsOnlyAfterSelection(){
        var p=catalog.ingest(observation("store-a","120.00"));
        var other=catalog.ingest(observation("store-b","110.00"));
        assertThat(other.id()).isEqualTo(p.id());
        assertThat(other.offers()).hasSize(2);
        assertThat(monitors.list()).isEmpty();
        assertThat(catalog.search("havit m4",true,null,List.of(),List.of(),null,null,Map.of(),10)).hasSize(1);
        assertThat(catalog.search("mouse",false,null,List.of(),List.of(),null,new BigDecimal("100"),Map.of(),10)).isEmpty();
        monitors.create(new MonitorService.Request(p.id(),"Mouses",new BigDecimal("100")));
        catalog.ingest(observation("store-a","99.00"));
        catalog.ingest(observation("store-a","99.00"));
        assertThat(monitors.alerts()).hasSize(2);
        assertThat(catalog.history(p.id())).hasSize(3);
    }
}
