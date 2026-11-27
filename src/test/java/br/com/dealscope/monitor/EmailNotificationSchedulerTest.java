package br.com.dealscope.monitor;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import static org.mockito.Mockito.*;
class EmailNotificationSchedulerTest {
    @Test void successMarksPendingAndFailureLeavesPending() throws Exception {
        var sender=mock(JavaMailSender.class);
        var delivery=mock(EmailDeliveryService.class);
        var id=UUID.randomUUID();
        when(delivery.pending()).thenReturn(List.of(new EmailDeliveryService.Pending(id,"Preço alterado",Instant.now())));
        var scheduler=new EmailNotificationScheduler(sender,delivery,"sender@example.com","owner@example.com");
        doThrow(new MailSendException("temporary")).when(sender).send(any(SimpleMailMessage.class));
        scheduler.deliver();
        verify(delivery,never()).markSent(anyList());
        doNothing().when(sender).send(any(SimpleMailMessage.class));
        scheduler.deliver();
        verify(delivery).markSent(List.of(id));
    }
}
