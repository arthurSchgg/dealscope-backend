package br.com.dealscope.integration.live;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;
class LiveRefreshServiceTest {
    @Test void skipsWhenNoActiveDueSelections(){
        var live=mock(LiveSearchService.class);
        var selections=mock(ExternalSelectionRepository.class);
        var service=mock(SelectionService.class);
        when(selections.due(any(),any(Pageable.class))).thenReturn(List.of());
        var result=new LiveRefreshService(live,selections,service).refresh();
        assertThat(result.status()).isEqualTo("NO_DUE_PRODUCTS");
        verifyNoInteractions(live,service);
    }
}
