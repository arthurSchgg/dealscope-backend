package br.com.dealscope;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@SpringBootTest(properties={
 "spring.datasource.url=jdbc:h2:mem:security;DB_CLOSE_DELAY=-1","spring.datasource.username=sa","spring.datasource.password=",
 "spring.flyway.enabled=false","spring.jpa.hibernate.ddl-auto=create-drop","dealscope.api-token=test-token-at-least-thirty-two-characters"
})
@AutoConfigureMockMvc
class SessionSecurityTest {
    @Autowired MockMvc mvc;
    @DynamicPropertySource static void owner(DynamicPropertyRegistry r){
        r.add("dealscope.owner.password-hash",()->new BCryptPasswordEncoder().encode("test-password-only"));
    }
    @Test void browserRequiresLoginAndCsrf() throws Exception{
        mvc.perform(get("/api/v1/monitors")).andExpect(status().isUnauthorized());
        var login=mvc.perform(formLogin().user("owner").password("test-password-only")).andExpect(status().is3xxRedirection()).andReturn();
        var session=(MockHttpSession)login.getRequest().getSession(false);
        mvc.perform(get("/api/v1/session").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.username").value("owner"));
        mvc.perform(post("/api/v1/products/search").session(session).contentType("application/json").content("{}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/products/search").session(session).with(csrf()).contentType("application/json").content("{}")).andExpect(status().isOk());
        mvc.perform(post("/api/v1/products/search").session(session).header("Authorization","Bearer wrong").contentType("application/json").content("{}")).andExpect(status().isUnauthorized());
    }
    @Test void bearerRemainsStateless() throws Exception{
        mvc.perform(post("/api/v1/products/search").header("Authorization","Bearer test-token-at-least-thirty-two-characters").contentType("application/json").content("{}")).andExpect(status().isOk());
    }
}
