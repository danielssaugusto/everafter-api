package br.com.tacheon.security;

import br.com.tacheon.account.User;
import br.com.tacheon.shared.persistence.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** Cada renovação gera um novo token na mesma sessão; o anterior fica marcado como usado. */
@Getter
@Entity
@Table(name = "refresh_tokens")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefreshToken extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    private UUID sessionId;

    @JdbcTypeCode(SqlTypes.CHAR)
    private String tokenHash;

    private Instant expiresAt;
    private Instant usedAt;
    private Instant revokedAt;

    public RefreshToken(User user, UUID sessionId, String tokenHash, Instant expiresAt) {
        this.user = user;
        this.sessionId = sessionId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }

    public boolean isActive(Instant now) {
        return revokedAt == null && now.isBefore(expiresAt);
    }

    /** Um token já usado só pode voltar dentro da tolerância, que cobre recarregar a página no meio da renovação. */
    public boolean isReplay(Instant now, Duration grace) {
        return usedAt != null && now.isAfter(usedAt.plus(grace));
    }

    public void markUsed(Instant now) {
        if (usedAt == null) {
            usedAt = now;
        }
    }
}
