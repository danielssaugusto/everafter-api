package br.com.tacheon.wedding;

import br.com.tacheon.account.User;
import br.com.tacheon.shared.persistence.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Vínculo de uma pessoa com um casamento. É a única fonte de permissão da plataforma. */
@Getter
@Entity
@Table(name = "wedding_participations")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WeddingParticipation extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Wedding wedding;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    @Enumerated(EnumType.STRING)
    private WeddingRole role;

    private boolean owner;

    private WeddingParticipation(Wedding wedding, User user, WeddingRole role, boolean owner) {
        this.wedding = wedding;
        this.user = user;
        this.role = role;
        this.owner = owner;
    }

    public static WeddingParticipation owner(Wedding wedding, User user, WeddingRole role) {
        return new WeddingParticipation(wedding, user, role, true);
    }

    public static WeddingParticipation member(Wedding wedding, User user, WeddingRole role) {
        return new WeddingParticipation(wedding, user, role, false);
    }

    /** Noivos e dono administram equipe e casamento; organizadores cuidam de convidados e programação. */
    public boolean canAdminister() {
        return owner || role.isCouple();
    }

    public void becomeOwner() {
        this.owner = true;
    }
}
