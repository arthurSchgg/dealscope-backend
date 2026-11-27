package br.com.dealscope.integration.live;
import java.util.List;
import static br.com.dealscope.integration.live.LiveModels.*;
public interface LiveProvider {
    Source source();
    boolean configured();
    int monthlyLimit();
    List<Candidate> search(String query);
    Detail detail(String remoteId);
}
