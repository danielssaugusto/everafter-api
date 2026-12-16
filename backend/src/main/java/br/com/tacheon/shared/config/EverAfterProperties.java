package br.com.tacheon.shared.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.Duration;
import java.time.ZoneId;

/** Configuração da plataforma. A aplicação não sobe se algo obrigatório estiver faltando. */
@Validated
@ConfigurationProperties("everafter")
public record EverAfterProperties(
        @NotNull URI publicUrl,
        @NotNull ZoneId timeZone,
        @NotBlank String mailFrom,
        @NotNull @Valid Security security
) {

    public record Security(
            @Base64Key String jwtSecret,
            @Base64Key String encryptionKey,
            @Base64Key String linkSecret,
            @NotNull Duration accessTokenTtl,
            @NotNull Duration refreshTokenTtl,
            @NotNull Duration refreshReuseGrace,
            boolean secureCookies,
            @Min(3) int maxFailedLogins,
            @NotNull Duration lockDuration,
            boolean apiDocsEnabled,
            @NotNull @Valid RateLimit rateLimit
    ) {
        /** Evita que os segredos apareçam em logs ou mensagens de erro. */
        @Override
        public String toString() {
            return "Security[segredos ocultos]";
        }
    }

    public record RateLimit(@Min(1) int authPerMinute, @Min(1) int publicPerMinute, @Min(1) int generalPerMinute) {
    }

    /** Monta um link do frontend com o token no fragmento, que nunca é enviado a servidores nem gravado em logs. */
    public String linkWithToken(String path, String token) {
        return publicUrl.toString().replaceAll("/+$", "") + path + "#" + token;
    }
}
