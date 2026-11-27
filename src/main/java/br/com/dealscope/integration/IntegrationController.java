package br.com.dealscope.integration;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1/integrations")
public class IntegrationController {
    private final OfferCollectorService collector;
    public IntegrationController(OfferCollectorService collector){this.collector=collector;}
    @GetMapping("/status") public OfferCollectorService.Status status(){return collector.status();}
    @PostMapping("/refresh") public OfferCollectorService.Run refresh(@RequestParam(defaultValue="true") boolean monitoredOnly){return collector.collect(monitoredOnly);}
}
