package br.com.dealscope.integration.live;

import java.time.YearMonth;
import java.time.ZoneOffset;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import static br.com.dealscope.integration.live.LiveModels.Source;

@Service
public class UsageBudget {
    private final JdbcTemplate jdbc;
    public UsageBudget(JdbcTemplate jdbc){this.jdbc=jdbc;}
    public int used(Source source){
        String month=YearMonth.now(ZoneOffset.UTC).toString();
        return jdbc.query("select calls from external_usage where provider=? and month_key=?",
            (rs,n)->rs.getInt(1),source.name(),month).stream().findFirst().orElse(0);
    }
    public void reserve(Source source,int limit){
        if(limit<=0)throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"External calls disabled by quota");
        String month=YearMonth.now(ZoneOffset.UTC).toString();
        int updated=jdbc.update("""
            insert into external_usage(provider,month_key,calls) values (?,?,1)
            on conflict(provider,month_key) do update set calls=external_usage.calls+1
            where external_usage.calls < ?
            """,source.name(),month,limit);
        if(updated==0)throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,"Monthly DealScope request limit reached");
    }
}
