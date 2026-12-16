package br.com.tacheon.email;

/** Evento publicado pelos serviços; o envio acontece fora da transação. */
public record EmailMessage(String to, String subject, String body) {
}
