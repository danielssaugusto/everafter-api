package br.com.tacheon.invite;

import br.com.tacheon.guest.Family;
import br.com.tacheon.shared.persistence.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Getter
@Entity
@Table(name = "invites")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Invite extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    private Family family;

    /** Incrementar gera outro link e invalida o anterior. */
    private int linkVersion;

    @JdbcTypeCode(SqlTypes.CHAR)
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    private InviteStatus status = InviteStatus.PENDING;

    private Instant sentAt;
    private Instant answeredAt;
    private String guestMessage;

    public Invite(Family family) {
        this.family = family;
    }

    public boolean isCancelled() {
        return status == InviteStatus.CANCELLED;
    }

    void useToken(int newLinkVersion, String newTokenHash) {
        this.linkVersion = newLinkVersion;
        this.tokenHash = newTokenHash;
        if (isCancelled()) {
            this.status = answeredAt == null ? InviteStatus.PENDING : InviteStatus.ANSWERED;
        }
    }

    void markSent(Instant now) {
        this.sentAt = now;
        if (status == InviteStatus.PENDING) {
            this.status = InviteStatus.SENT;
        }
    }

    void markAnswered(String message, Instant now) {
        this.status = InviteStatus.ANSWERED;
        this.guestMessage = message;
        this.answeredAt = now;
    }

    void cancel() {
        this.status = InviteStatus.CANCELLED;
    }
}
