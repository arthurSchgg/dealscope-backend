package br.com.dealscope.config;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.web.util.HtmlUtils;

@Controller
public class SessionController {
    public record Session(String username,String csrfToken,String csrfHeader){}
    @GetMapping("/api/v1/session") @ResponseBody
    public Session session(Authentication authentication,CsrfToken csrf){
        return new Session(authentication.getName(),csrf==null?null:csrf.getToken(),csrf==null?null:csrf.getHeaderName());
    }
    @GetMapping(value="/login",produces=MediaType.TEXT_HTML_VALUE) @ResponseBody
    public String login(CsrfToken csrf,@RequestParam(required=false) String error,@RequestParam(required=false) String logout){
        String message=error!=null?"Credenciais inválidas.":logout!=null?"Sessão encerrada.":"Acesse seu workspace privado.";
        return """
            <!doctype html><html lang="pt-BR"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1">
            <title>DealScope | Login</title><link rel="stylesheet" href="/assets/login.css"></head>
            <body><main><span class="brand">◉ DealScope</span><h1>Entrar</h1><p>%s</p>
            <form method="post" action="/login"><label>Usuário<input name="username" autocomplete="username" required></label>
            <label>Senha<input name="password" type="password" autocomplete="current-password" required></label>
            <input type="hidden" name="%s" value="%s"><button type="submit">Entrar</button></form></main></body></html>
            """.formatted(message,HtmlUtils.htmlEscape(csrf.getParameterName()),HtmlUtils.htmlEscape(csrf.getToken()));
    }
}
