package br.com.tacheon.email;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Envia depois do commit: um rollback nunca gera e-mail e um SMTP lento nunca segura a requisição. */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailDispatcher {

    private final EmailSender emailSender;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void dispatch(EmailMessage message) {
        try {
            emailSender.send(message);
        } catch (RuntimeException e) {
            log.error("E-mail \"{}\" não foi enviado após todas as tentativas", message.subject(), e);
        }
    }
}
