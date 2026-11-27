package br.com.dealscope.integration.live;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class LiveModels {
    private LiveModels(){}
    public enum Source { GOOGLE_SHOPPING, MERCADO_LIVRE }
    public record Candidate(Source source,String remoteId,String title,String store,BigDecimal price,String imageUrl,String url){}
    public record Quote(String key,String store,String title,BigDecimal price,BigDecimal shipping,String url, String stockStatus){}
    public record Detail(Source source,String remoteId,String title,String brand,String imageUrl,List<Quote> offers,Instant observedAt){}
    public record SearchResult(List<Candidate> products,List<String> warnings){}
    public record Preview(UUID previewId,Detail product,Instant expiresAt){}
}
