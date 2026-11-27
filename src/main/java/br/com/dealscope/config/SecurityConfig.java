package br.com.dealscope.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
    @Bean UserDetailsService owner(@Value("${dealscope.owner.username:owner}") String username,
                                   @Value("${dealscope.owner.password-hash:}") String hash,
                                   @Value("${DEALSCOPE_OWNER_INITIAL_PASSWORD:}") String initialPassword,
                                   PasswordEncoder encoder){
        if(hash.isBlank()&&!initialPassword.isBlank()){
            if(initialPassword.length()<16 || initialPassword.getBytes(StandardCharsets.UTF_8).length>72)
                throw new IllegalStateException("Initial owner password must contain 16-72 UTF-8 bytes");
            hash=encoder.encode(initialPassword);
        }
        var users=new InMemoryUserDetailsManager();
        if(!hash.isBlank()){
            if(!hash.matches("\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}"))
                throw new IllegalStateException("DEALSCOPE_OWNER_PASSWORD_HASH must be a BCrypt hash");
            users.createUser(User.withUsername(username).password(hash).roles("OWNER").build());
        }
        return users;
    }

    // Explicit Bearer requests never use the browser's session.
    @Bean @Order(1)
    SecurityFilterChain bearer(HttpSecurity http,@Value("${dealscope.api-token}") String token) throws Exception {
        if(token.length()<32)throw new IllegalStateException("DEALSCOPE_API_TOKEN must contain at least 32 characters");
        var filter=new OncePerRequestFilter(){
            @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)
                    throws ServletException,IOException{
                String header=req.getHeader("Authorization");
                if(header!=null&&header.startsWith("Bearer ")&&MessageDigest.isEqual(
                        header.substring(7).getBytes(StandardCharsets.UTF_8),token.getBytes(StandardCharsets.UTF_8))){
                    SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                        "api-owner",null,List.of(new SimpleGrantedAuthority("ROLE_OWNER"))));
                }
                chain.doFilter(req,res);
            }
        };
        return http.securityMatcher(req->{String h=req.getHeader("Authorization");return h!=null&&h.startsWith("Bearer ");})
            .csrf(c->c.disable()).requestCache(c->c.disable())
            .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a->a.anyRequest().hasRole("OWNER"))
            .exceptionHandling(e->e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .addFilterBefore(filter,UsernamePasswordAuthenticationFilter.class).build();
    }

    // Same-origin browser UI. No registration; owner is configured by environment.
    @Bean @Order(2)
    SecurityFilterChain browser(HttpSecurity http) throws Exception{
        return http
            .csrf(c->c.csrfTokenRepository(new HttpSessionCsrfTokenRepository()))
            .authorizeHttpRequests(a->a.requestMatchers("/login","/assets/login.css","/error").permitAll().anyRequest().hasRole("OWNER"))
            .addFilterBefore(new LoginRateLimitFilter(),UsernamePasswordAuthenticationFilter.class)
            .formLogin(f->f.loginPage("/login").defaultSuccessUrl("/",true).permitAll())
            .logout(l->l.logoutSuccessUrl("/login?logout").invalidateHttpSession(true).deleteCookies("JSESSIONID"))
            .exceptionHandling(e->e.defaultAuthenticationEntryPointFor(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),new AntPathRequestMatcher("/api/**")))
            .headers(h->h.contentSecurityPolicy(c->c.policyDirectives("default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' https: data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'")))
            .build();
    }
}
