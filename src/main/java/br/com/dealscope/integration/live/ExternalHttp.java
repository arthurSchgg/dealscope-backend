package br.com.dealscope.integration.live;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;
import javax.net.ssl.HttpsURLConnection;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ExternalHttp {
    private final ObjectMapper mapper;
    public ExternalHttp(ObjectMapper mapper){this.mapper=mapper;}
    public JsonNode get(String base,Map<String,String> params,String bearer){
        String query=params.entrySet().stream().map(e->encode(e.getKey())+"="+encode(e.getValue())).collect(Collectors.joining("&"));
        try{
            HttpsURLConnection c=(HttpsURLConnection)URI.create(base+(query.isEmpty()?"":"?"+query)).toURL().openConnection();
            c.setInstanceFollowRedirects(false);c.setConnectTimeout(5000);c.setReadTimeout(20000);
            c.setRequestProperty("Accept","application/json");
            if(bearer!=null&&!bearer.isBlank())c.setRequestProperty("Authorization","Bearer "+bearer);
            try{
                int code=c.getResponseCode();
                if(code==429)throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"External provider limit reached");
                if(code==401||code==403)throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Provider authorization refused");
                if(code!=200)throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"External provider unavailable");
                try(InputStream in=c.getInputStream()){
                    byte[] data=in.readNBytes(5*1024*1024+1);
                    if(data.length>5*1024*1024)throw new IOException("Oversized response");
                    JsonNode root=mapper.readTree(data);
                    if(root==null||!root.isObject()||root.hasNonNull("error"))throw new IOException("Invalid provider response");
                    return root;
                }
            }finally{c.disconnect();}
        }catch(IOException|IllegalArgumentException e){
            // Do not log the request URI: it may include an API key.
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"External provider request failed");
        }
    }
    private static String encode(String value){return URLEncoder.encode(value,StandardCharsets.UTF_8);}
}
