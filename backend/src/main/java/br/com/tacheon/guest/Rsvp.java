package br.com.tacheon.guest;

import br.com.tacheon.shared.crypto.EncryptedStringConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.Instant;

/** Resposta de presença. As restrições alimentares podem revelar dados de saúde, por isso são criptografadas. */
@Embeddable
public record Rsvp(
        @Enumerated(EnumType.STRING) @Column(name = "rsvp_status") RsvpStatus status,
        @Convert(converter = EncryptedStringConverter.class) @Column(name = "dietary_notes") String dietaryNotes,
        @Column(name = "rsvp_answered_at") Instant answeredAt) {

    public static Rsvp pending() {
        return new Rsvp(RsvpStatus.PENDING, null, null);
    }
}
