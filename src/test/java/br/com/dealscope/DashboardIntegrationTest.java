package br.com.dealscope;
import br.com.dealscope.dashboard.DashboardController;
import br.com.dealscope.catalog.CatalogService;
import br.com.dealscope.catalog.CatalogDtos.*;
import br.com.dealscope.monitor.MonitorService;
import br.com.dealscope.favorite.FavoriteService;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
@SpringBootTest(properties={
 "spring.datasource.url=jdbc:h2:mem:dashboard;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=",
 "spring.flyway.enabled=false","spring.jpa.hibernate.ddl-auto=create-drop","dealscope.api-token=test-token-at-least-thirty-two-characters"
})
@Transactional
class DashboardIntegrationTest {
    @Autowired DashboardController dashboard;
    @Autowired CatalogService catalog;
    @Autowired MonitorService monitors;
    @Autowired FavoriteService favorites;
    @Test void overviewUsesPersistedData(){
        var p=catalog.ingest(new Observation(new ProductInput("Mouse X","Marca","X","mouse","preto",null,Map.of()),
            "Loja","1","https://example.com/x",new BigDecimal("80.00"),null,true));
        favorites.add(p.id());
        monitors.create(new MonitorService.Request(p.id(),"Periféricos",new BigDecimal("75")));
        var overview=dashboard.overview();
        assertThat(overview.products()).isEqualTo(1);
        assertThat(overview.activeMonitors()).isEqualTo(1);
        assertThat(overview.favorites()).isEqualTo(1);
        assertThat(overview.recentMonitors().getFirst().product().id()).isEqualTo(p.id());
    }
}
