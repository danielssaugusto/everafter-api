package br.com.tacheon.notification;

import br.com.tacheon.account.User;
import br.com.tacheon.shared.persistence.BaseEntity;
import br.com.tacheon.wedding.Wedding;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Entity
@Table(name = "notifications")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    private Wedding wedding;

    @Enumerated(EnumType.STRING)
    private NotificationType type;

    private String title;
    private String message;
    private Instant readAt;

    public Notification(User user, Wedding wedding, NotificationType type, String title, String message) {
        this.user = user;
        this.wedding = wedding;
        this.type = type;
        this.title = title;
        this.message = message;
    }
}
