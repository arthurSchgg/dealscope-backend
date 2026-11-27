package br.com.dealscope.integration;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix="dealscope.integration")
public class IntegrationProperties {
    private List<Feed> feeds = new ArrayList<>();
    public List<Feed> getFeeds(){return feeds;}
    public void setFeeds(List<Feed> feeds){this.feeds=feeds;}
    public static class Feed {
        private String store;
        private String url;
        private String token;
        public String getStore(){return store;}
        public void setStore(String store){this.store=store;}
        public String getUrl(){return url;}
        public void setUrl(String url){this.url=url;}
        public String getToken(){return token;}
        public void setToken(String token){this.token=token;}
    }
}
