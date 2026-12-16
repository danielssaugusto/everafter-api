package br.com.tacheon.team;

import br.com.tacheon.shared.persistence.BaseEntity;
import br.com.tacheon.wedding.Wedding;
import br.com.tacheon.wedding.WeddingRole;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Getter
@Entity
@Table(name = "team_invitations")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TeamInvitation extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Wedding wedding;

    private String email;

    @Enumerated(EnumType.STRING)
    private WeddingRole role;

    @JdbcTypeCode(SqlTypes.CHAR)
    private String tokenHash;

    private Instant expiresAt;

    public TeamInvitation(Wedding wedding, String email) {
        this.wedding = wedding;
        this.email = email;
    }

    /** Reenviar troca o token, o que invalida o link anterior. */
    public void renew(WeddingRole newRole, String newTokenHash, Instant newExpiresAt) {
        this.role = newRole;
        this.tokenHash = newTokenHash;
        this.expiresAt = newExpiresAt;
    }
}
