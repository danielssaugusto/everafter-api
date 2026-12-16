package br.com.tacheon.email;

import br.com.tacheon.shared.config.EverAfterProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EmailSender {

    private final JavaMailSender mailSender;
    private final EverAfterProperties properties;

    @Retryable(includes = MailException.class, maxRetries = 3, delay = 1000, multiplier = 3)
    public void send(EmailMessage message) {
        SimpleMailMessage email = new SimpleMailMessage();
        email.setFrom(properties.mailFrom());
        email.setTo(message.to());
        email.setSubject(message.subject());
        email.setText(message.body());
        mailSender.send(email);
    }
}
