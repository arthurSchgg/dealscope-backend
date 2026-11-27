package br.com.dealscope.integration;

import br.com.dealscope.catalog.CatalogDtos.Observation;
import br.com.dealscope.catalog.CatalogDtos.ProductInput;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import javax.net.ssl.HttpsURLConnection;

/** Adapter for an explicitly authorized, normalized BRL catalog feed. */
public final class JsonFeedProvider implements StoreProvider {
    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final int MAX_ROWS = 5000;
    private final String store;
    private final URI url;
    private final String token;
    private final ObjectMapper mapper;
    public JsonFeedProvider(String store, String url, String token, ObjectMapper mapper){
        if(store==null || store.isBlank() || store.length()>100) throw new IllegalArgumentException("Invalid feed store");
        this.store=store.strip();
        this.url=URI.create(url);
        if(!"https".equalsIgnoreCase(this.url.getScheme()) || this.url.getHost()==null ||
            this.url.getUserInfo()!=null || this.url.getFragment()!=null)
            throw new IllegalArgumentException("Feed URL must use HTTPS without user info or fragment");
        this.token=token;this.mapper=mapper;
    }
    @Override public String store(){return store;}
    public record FeedOffer(ProductInput product,String externalId,String url,BigDecimal price,BigDecimal shipping,Boolean available){}
    @Override public List<Observation> fetch() throws IOException {
        HttpsURLConnection connection=(HttpsURLConnection)url.toURL().openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(10000);
        connection.setRequestProperty("Accept","application/json");
        if(token!=null && !token.isBlank()) connection.setRequestProperty("Authorization","Bearer "+token);
        try{
            if(connection.getResponseCode()!=200) throw new IOException("Feed did not return HTTP 200");
            if(connection.getContentLengthLong()>MAX_BYTES) throw new IOException("Feed too large");
            try(InputStream input=connection.getInputStream()){
                byte[] data=input.readNBytes(MAX_BYTES+1);
                if(data.length>MAX_BYTES) throw new IOException("Feed too large");
                return parse(data);
            }
        } finally {connection.disconnect();}
    }
    List<Observation> parse(byte[] data) throws IOException {
        FeedOffer[] rows=mapper.readValue(data,FeedOffer[].class);
        if(rows==null || rows.length>MAX_ROWS) throw new IOException("Invalid or oversized feed");
        List<Observation> result=new ArrayList<>(rows.length);
        for(FeedOffer row:rows){
            if(row==null) throw new IOException("Null feed entry");
            result.add(new Observation(row.product(),store,row.externalId(),row.url(),row.price(),row.shipping(),row.available()));
        }
        return result;
    }
}
