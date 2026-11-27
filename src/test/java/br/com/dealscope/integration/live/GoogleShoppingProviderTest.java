package br.com.dealscope.integration.live;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
class GoogleShoppingProviderTest {
    private final ObjectMapper mapper=new ObjectMapper();
    @Test void separatesProductsAndRejectsForeignCurrency() throws Exception {
        var root=mapper.readTree("""
            {"shopping_results":[
              {"product_id":"123","title":"Mouse X","source":"Loja A","price":"R$ 99,90","extracted_price":99.90},
              {"product_id":"123","title":"Mouse X","source":"Loja B","price":"R$ 90,00","extracted_price":90},
              {"product_id":"124","title":"Mouse Y","price":"$ 10","extracted_price":10}
            ]}
            """);
        var result=GoogleShoppingProvider.parseSearch(root);
        assertThat(result).hasSize(1);assertThat(result.getFirst().price()).isEqualByComparingTo("90");
    }
    @Test void retainsVariantParametersAndStripsTracking(){
        assertThat(RemoteParsing.canonicalOfferKey("A","https://example.com/p?variant=red&utm_source=x"))
            .isEqualTo(RemoteParsing.canonicalOfferKey("A","https://example.com/p?variant=red&utm_source=y"))
            .isNotEqualTo(RemoteParsing.canonicalOfferKey("A","https://example.com/p?variant=blue"));
    }
    @Test void detailsRetainUnknownStockAndRejectUsedOffers() throws Exception {
        var detail=GoogleShoppingProvider.parseDetail("123",mapper.readTree("""
            {"product_results":{"title":"Mouse X","brand":"Marca","stores":[
            {"name":"Loja A","link":"https://example.com/a","price":"R$ 99,90","extracted_price":99.90},
            {"name":"Loja B","link":"https://example.com/b","price":"R$ 80","extracted_price":80,"condition":"Used"}]}}
            """));
        assertThat(detail.offers()).hasSize(1);
        assertThat(detail.offers().getFirst().stockStatus()).isEqualTo("UNKNOWN");
        assertThat(detail.offers().getFirst().shipping()).isNull();
    }
}
