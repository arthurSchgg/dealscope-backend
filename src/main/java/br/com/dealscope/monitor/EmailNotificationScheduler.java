package br.com.dealscope.monitor;

import jakarta.mail.internet.InternetAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name="dealscope.email.enabled",havingValue="true")
public class EmailNotificationScheduler {
    private static final Logger log=LoggerFactory.getLogger(EmailNotificationScheduler.class);
    private final JavaMailSender sender;
    private final EmailDeliveryService delivery;
    private final String from;
    private final String to;
    public EmailNotificationScheduler(JavaMailSender sender,EmailDeliveryService delivery,
        @Value("${dealscope.email.from}") String from,@Value("${dealscope.email.to}") String to) throws Exception {
        this.sender=sender;this.delivery=delivery;
        this.from=validate(from);this.to=validate(to);
    }
    private static String validate(String address) throws Exception {
        InternetAddress parsed=new InternetAddress(address,true);parsed.validate();return parsed.getAddress();
    }
    @Scheduled(fixedDelayString="${dealscope.email.interval-ms:300000}",initialDelayString="${dealscope.email.interval-ms:300000}")
    public void deliver(){
        var pending=delivery.pending();
        if(pending.isEmpty())return;
        SimpleMailMessage message=new SimpleMailMessage();
        message.setFrom(from);message.setTo(to);
        message.setSubject("DealScope — "+pending.size()+" alerta(s) de preço");
        StringBuilder body=new StringBuilder("Atualizações dos seus monitoramentos:\n\n");
        pending.forEach(n->body.append(n.message()).append("\n").append(n.createdAt()).append("\n\n"));
        message.setText(body.toString());
        try{sender.send(message);}
        catch(MailException e){log.warn("Email delivery failed; pending alerts will be retried");return;}
        delivery.markSent(pending.stream().map(EmailDeliveryService.Pending::id).toList());
    }
}
