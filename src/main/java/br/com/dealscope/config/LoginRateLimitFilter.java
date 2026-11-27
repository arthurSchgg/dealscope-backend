package br.com.dealscope.config;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayDeque;
import org.springframework.web.filter.OncePerRequestFilter;

/** Global rolling window for a single-owner local application; no reliance on spoofable forwarding headers. */
final class LoginRateLimitFilter extends OncePerRequestFilter {
    private final ArrayDeque<Instant> attempts=new ArrayDeque<>();
    private synchronized boolean reserve(){
        Instant now=Instant.now(),cutoff=now.minusSeconds(300);
        while(!attempts.isEmpty()&&!attempts.peekFirst().isAfter(cutoff))attempts.removeFirst();
        if(attempts.size()>=10)return false;
        attempts.addLast(now);return true;
    }
    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)
            throws ServletException,IOException{
        if("POST".equals(req.getMethod())&&(req.getContextPath()+"/login").equals(req.getRequestURI())&&!reserve()){
            res.setHeader("Retry-After","300");res.sendError(429);return;
        }
        chain.doFilter(req,res);
    }
}
