package br.com.tacheon.invite;

import br.com.tacheon.shared.config.EverAfterProperties;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;

/**
 * Deriva o token do convite com HMAC em vez de guardá-lo. Assim o casal pode copiar o link quando quiser,
 * mas quem obtiver só o banco de dados não consegue montar nenhum link.
 */
@Component
public class InviteLinks {

    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKeySpec key;
    private final EverAfterProperties properties;

    public InviteLinks(EverAfterProperties properties) {
        this.properties = properties;
        this.key = new SecretKeySpec(Base64.getDecoder().decode(properties.security().linkSecret()), ALGORITHM);
    }

    String linkFor(Invite invite) {
        return properties.linkWithToken("/convite", tokenFor(invite, invite.getLinkVersion()));
    }

    String tokenFor(Invite invite, int linkVersion) {
        String subject = invite.getFamily().getId() + ":" + linkVersion;
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            byte[] signature = mac.doFinal(subject.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC indisponível", e);
        }
    }
}
