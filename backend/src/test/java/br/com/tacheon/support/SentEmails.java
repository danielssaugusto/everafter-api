package br.com.tacheon.support;

import br.com.tacheon.email.EmailMessage;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Guarda os e-mails publicados para que os testes leiam os links. */
@Component
public class SentEmails {

    private static final Pattern TOKEN = Pattern.compile("#([A-Za-z0-9_-]{43})");

    private final List<EmailMessage> messages = new CopyOnWriteArrayList<>();

    @EventListener
    void record(EmailMessage message) {
        messages.add(message);
    }

    public EmailMessage lastTo(String email) {
        return messages.stream()
                .filter(message -> message.to().equals(email))
                .reduce((first, second) -> second)
                .orElseThrow(() -> new AssertionError("Nenhum e-mail para " + email));
    }

    public String lastTokenTo(String email) {
        Matcher matcher = TOKEN.matcher(lastTo(email).body());
        if (!matcher.find()) {
            throw new AssertionError("E-mail sem link com token");
        }
        return matcher.group(1);
    }
}
