package br.com.dealscope.integration.live;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;

final class RemoteParsing {
    private RemoteParsing(){}
    static String text(JsonNode n,String key){return n.path(key).isTextual()?n.path(key).asText().strip():null;}
    static String safeUrl(String s){
        if(s==null||s.length()>1000)return null;
        try{URI u=URI.create(s);return "https".equalsIgnoreCase(u.getScheme())&&u.getHost()!=null&&u.getUserInfo()==null?s:null;}
        catch(IllegalArgumentException e){return null;}
    }
    static BigDecimal money(JsonNode n,String key){
        JsonNode v=n.path(key);if(!v.isNumber())return null;
        BigDecimal price=v.decimalValue().stripTrailingZeros();
        return price.signum()>=0&&price.scale()<=2&&price.compareTo(new BigDecimal("9999999999.99"))<=0?price:null;
    }
    static boolean brl(JsonNode n,String key){String value=text(n,key);return value!=null&&value.startsWith("R$");}
    static boolean validId(String id){return id!=null&&id.matches("[A-Za-z0-9_-]{1,100}");}
    static String trim(String s,int max){return s==null?null:s.substring(0,Math.min(s.length(),max));}
    static String key(String value){
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}
        catch(java.security.NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    static String canonicalOfferKey(String store,String link){
        URI u=URI.create(link);
        String query=u.getRawQuery();
        // Keep product-specific query parameters; discard only known tracking parameters.
        String filtered=query==null?"":java.util.Arrays.stream(query.split("&"))
            .filter(v->!v.toLowerCase(Locale.ROOT).matches("(utm_[^=]*|srsltid|gclid|fbclid|msclkid)=.*"))
            .sorted().collect(java.util.stream.Collectors.joining("&"));
        return key(store.toLowerCase(Locale.ROOT)+"|"+u.getHost().toLowerCase(Locale.ROOT)+"|"+u.getRawPath()+"|"+filtered);
    }
}
