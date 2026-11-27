package br.com.dealscope.integration;
import br.com.dealscope.catalog.*;
import br.com.dealscope.catalog.CatalogDtos.*;
import jakarta.validation.Validation;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class OfferCollectorServiceTest {
    @Test void scheduledCollectionImportsOnlyActiveMonitorsAndReportsFailures() throws Exception {
        var registry=mock(StoreProviderRegistry.class);
        var catalog=mock(CatalogService.class);
        var products=mock(ProductRepository.class);
        var one=new ProductInput("Mouse A","Brand","A","mouse","black",null,Map.of());
        var two=new ProductInput("Mouse B","Brand","B","mouse","black",null,Map.of());
        var a=new Observation(one,"store","1","https://example.com/a",new BigDecimal("99.90"),null,true);
        var b=new Observation(two,"store","2","https://example.com/b",new BigDecimal("99.90"),null,true);
        var valid=mock(StoreProvider.class);when(valid.store()).thenReturn("store");when(valid.fetch()).thenReturn(List.of(a,b));
        var failed=mock(StoreProvider.class);when(failed.store()).thenReturn("failed");when(failed.fetch()).thenThrow(new java.io.IOException("network"));
        when(registry.providers()).thenReturn(List.of(valid,failed));
        when(products.findActiveMonitorIdentityKeys()).thenReturn(List.of(CatalogService.identityKey(one)));
        try(var factory=Validation.buildDefaultValidatorFactory()){
            var collector=new OfferCollectorService(registry,catalog,products,factory.getValidator());
            var result=collector.collect(true);
            assertThat(result.status()).isEqualTo("PARTIAL");
            assertThat(result.stores().getFirst().imported()).isEqualTo(1);
            assertThat(result.stores().getFirst().skipped()).isEqualTo(1);
            verify(catalog).ingest(a);verify(catalog,never()).ingest(b);
            assertThat(collector.status().lastRun()).isEqualTo(result);
        }
    }
    @Test void noSourcesDoesNotInventResults(){
        var registry=mock(StoreProviderRegistry.class);when(registry.providers()).thenReturn(List.of());
        try(var factory=Validation.buildDefaultValidatorFactory()){
            var collector=new OfferCollectorService(registry,mock(CatalogService.class),mock(ProductRepository.class),factory.getValidator());
            assertThat(collector.collect(false).status()).isEqualTo("NO_CONFIGURED_SOURCES");
        }
    }
}
