package br.com.tacheon.email;

import br.com.tacheon.shared.config.EverAfterProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component
@RequiredArgsConstructor
public class EmailTemplates {

    private static final DateTimeFormatter LONG_DATE =
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.of("pt", "BR"));

    private final EverAfterProperties properties;

    public EmailMessage verifyEmail(String to, String name, String token) {
        return new EmailMessage(to, "Confirme seu e-mail no EverAfter", """
                Olá, %s!

                Confirme seu e-mail para começar a organizar o casamento:
                %s

                O link vale por 24 horas. Se você não criou esta conta, ignore esta mensagem.
                """.formatted(name, properties.linkWithToken("/confirmar-email", token)));
    }

    public EmailMessage accountAlreadyExists(String to, String name) {
        return new EmailMessage(to, "Você já tem uma conta no EverAfter", """
                Olá, %s!

                Alguém tentou criar uma conta com este e-mail, mas você já tem uma.
                Para entrar: %s/entrar

                Esqueceu a senha? Use a opção "Esqueci minha senha". Se não foi você, ignore esta mensagem.
                """.formatted(name, properties.publicUrl()));
    }

    public EmailMessage resetPassword(String to, String name, String token) {
        return new EmailMessage(to, "Redefina sua senha do EverAfter", """
                Olá, %s!

                Para criar uma nova senha, abra o link abaixo:
                %s

                O link vale por 30 minutos e só funciona uma vez. Se você não pediu isso, ignore esta mensagem.
                """.formatted(name, properties.linkWithToken("/redefinir-senha", token)));
    }

    public EmailMessage passwordChanged(String to, String name) {
        return new EmailMessage(to, "Sua senha do EverAfter foi alterada", """
                Olá, %s!

                Sua senha acabou de ser alterada e todas as sessões abertas foram encerradas.
                Se não foi você, redefina a senha agora: %s/esqueci-senha
                """.formatted(name, properties.publicUrl()));
    }

    public EmailMessage teamInvitation(String to, String inviterName, String weddingTitle, String token) {
        return new EmailMessage(to, "Convite para organizar um casamento no EverAfter", """
                Olá!

                %s convidou você para ajudar a organizar "%s".

                Entre ou crie sua conta com este mesmo e-mail e aceite o convite:
                %s

                O link vale por 7 dias.
                """.formatted(inviterName, weddingTitle, properties.linkWithToken("/convite-equipe", token)));
    }

    public EmailMessage weddingInvite(
            String to, String familyName, String weddingTitle, LocalDate eventDate, LocalDate deadline, String link) {
        return new EmailMessage(to, "Você recebeu um convite de casamento", """
                %s,

                Vocês estão convidados para "%s", em %s.

                Vejam o convite e confirmem a presença até %s:
                %s
                """.formatted(familyName, weddingTitle, LONG_DATE.format(eventDate), LONG_DATE.format(deadline), link));
    }
}
