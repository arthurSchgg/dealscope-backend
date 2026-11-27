package br.com.dealscope.integration;

import br.com.dealscope.catalog.CatalogDtos.Observation;
import java.util.List;

public interface StoreProvider {
    String store();
    List<Observation> fetch() throws Exception;
}
