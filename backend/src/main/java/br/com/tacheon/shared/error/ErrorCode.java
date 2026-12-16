package br.com.tacheon.shared.error;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Catálogo único de erros de negócio: código estável para o frontend, status HTTP e mensagem. */
@Getter
public enum ErrorCode {

    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED,
            "E-mail ou senha incorretos, ou conta bloqueada por excesso de tentativas. Aguarde 15 minutos ou redefina a senha."),
    INVALID_SESSION(HttpStatus.UNAUTHORIZED, "Sua sessão expirou. Entre novamente."),
    EMAIL_NOT_VERIFIED(HttpStatus.FORBIDDEN, "Confirme seu e-mail antes de entrar."),
    INVALID_LINK(HttpStatus.BAD_REQUEST, "Este link é inválido ou já expirou. Peça um novo."),
    WRONG_PASSWORD(HttpStatus.UNPROCESSABLE_CONTENT, "A senha atual está incorreta."),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "Você não tem permissão para fazer isso."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "Não encontramos o que você procura."),
    INVITE_NOT_FOUND(HttpStatus.NOT_FOUND, "Convite não encontrado. Peça um novo link aos noivos."),
    RSVP_CLOSED(HttpStatus.CONFLICT, "O prazo para confirmar presença já terminou. Fale com os noivos."),
    INVITE_CANCELLED(HttpStatus.CONFLICT, "Este convite está cancelado. Gere um novo link antes de enviar."),
    CONTACT_EMAIL_MISSING(HttpStatus.CONFLICT, "Cadastre um e-mail de contato para enviar o convite."),
    ALREADY_MEMBER(HttpStatus.CONFLICT, "Essa pessoa já faz parte da equipe."),
    OWNER_CANNOT_LEAVE(HttpStatus.CONFLICT, "O dono do casamento não pode ser removido da equipe."),
    TEAM_INVITATION_OTHER_EMAIL(HttpStatus.FORBIDDEN, "Este convite foi enviado para outro e-mail."),
    INVALID_DATES(HttpStatus.UNPROCESSABLE_CONTENT, "O prazo de confirmação precisa ser até a data do casamento."),
    INVALID_GUESTS(HttpStatus.UNPROCESSABLE_CONTENT, "A lista de convidados enviada não corresponde a esta família."),
    LIMIT_REACHED(HttpStatus.CONFLICT, "Você atingiu o limite de registros permitido."),
    CONCURRENT_CHANGE(HttpStatus.CONFLICT, "Outra pessoa alterou este registro. Atualize a página e tente de novo."),
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "Muitas tentativas em pouco tempo. Aguarde um minuto."),
    PAYLOAD_TOO_LARGE(HttpStatus.CONTENT_TOO_LARGE, "O conteúdo enviado é grande demais."),
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "Revise os campos destacados."),
    MALFORMED_REQUEST(HttpStatus.BAD_REQUEST, "A requisição está em um formato inválido."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Algo falhou do nosso lado. Tente novamente em instantes.");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }
}
