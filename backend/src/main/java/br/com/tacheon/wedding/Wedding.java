package br.com.tacheon.wedding;

import br.com.tacheon.shared.error.BusinessException;
import br.com.tacheon.shared.error.ErrorCode;
import br.com.tacheon.shared.persistence.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Entity
@Table(name = "weddings")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Wedding extends BaseEntity {

    private String title;
    private LocalDate eventDate;
    private LocalTime eventTime;
    private String venue;
    private String address;
    private String welcomeText;
    private LocalDate rsvpDeadline;

    public Wedding(WeddingDetails details) {
        update(details);
    }

    public final void update(WeddingDetails details) {
        if (details.rsvpDeadline().isAfter(details.eventDate())) {
            throw new BusinessException(ErrorCode.INVALID_DATES);
        }
        this.title = details.title();
        this.eventDate = details.eventDate();
        this.eventTime = details.eventTime();
        this.venue = details.venue();
        this.address = details.address();
        this.welcomeText = details.welcomeText();
        this.rsvpDeadline = details.rsvpDeadline();
    }

    public boolean acceptsRsvpOn(LocalDate today) {
        return !today.isAfter(rsvpDeadline);
    }
}
