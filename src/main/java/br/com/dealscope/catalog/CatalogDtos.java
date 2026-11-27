package br.com.dealscope.catalog;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
public final class CatalogDtos {
    private CatalogDtos(){}
    public record ProductInput(@NotBlank @Size(max=200) String name,@NotBlank @Size(max=100) String brand,
        @NotBlank @Size(max=120) String model,@NotBlank @Size(max=100) String category,
        @NotNull @Size(max=120) String variant,@Size(max=1000) String imageUrl,
        @NotNull @Size(max=40) Map<@NotBlank @Size(max=80) String,@NotBlank @Size(max=200) String> specifications){}
    public record Observation(@NotNull @Valid ProductInput product,@NotBlank @Size(max=100) String store,
        @NotBlank @Size(max=160) String externalId,@NotBlank @Size(max=1000) String url,
        @NotNull @DecimalMin("0.00") @Digits(integer=10,fraction=2) BigDecimal price,
        @DecimalMin("0.00") @Digits(integer=10,fraction=2) BigDecimal shipping,@NotNull Boolean available){}
    public record OfferView(UUID id,String store,String url,BigDecimal price,BigDecimal shipping,BigDecimal total,
        boolean available,Instant checkedAt,String stockStatus){}
    public record ProductView(UUID id,String name,String brand,String model,String category,String variant,String imageUrl,
        Map<String,String> specifications,BigDecimal lowestPrice,List<OfferView> offers){}
    public record HistoryView(UUID offerId,BigDecimal price,BigDecimal shipping,boolean available,Instant observedAt){}
}
