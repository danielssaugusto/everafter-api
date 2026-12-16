package br.com.tacheon.guest;

import br.com.tacheon.invite.Invite;
import br.com.tacheon.invite.InviteStatus;
import br.com.tacheon.shared.validation.EmailAddress;
import br.com.tacheon.shared.validation.Phone;
import br.com.tacheon.shared.validation.PlainText;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class GuestDtos {

    private GuestDtos() {
    }

    public record GuestRequest(
            UUID id,
            @NotBlank(message = "Informe o nome") @Size(max = 100, message = "Use até 100 caracteres") @PlainText String name,
            @NotNull(message = "Escolha a faixa etária") AgeGroup ageGroup) {

        GuestData toData() {
            return new GuestData(id, name.strip(), ageGroup);
        }
    }

    public record FamilyRequest(
            @NotBlank(message = "Dê um nome à família") @Size(max = 100, message = "Use até 100 caracteres") @PlainText String name,
            @EmailAddress String contactEmail,
            @Phone String contactPhone,
            @NotEmpty(message = "Inclua ao menos um convidado")
            @Size(max = 20, message = "Cada família pode ter até 20 convidados")
            List<@NotNull @Valid GuestRequest> guests) {
    }

    public record GuestResponse(
            UUID id, String name, AgeGroup ageGroup, RsvpStatus rsvpStatus, String dietaryNotes, Instant answeredAt) {

        static GuestResponse of(Guest guest) {
            return new GuestResponse(
                    guest.getId(), guest.getName(), guest.getAgeGroup(), guest.getRsvp().status(),
                    guest.getRsvp().dietaryNotes(), guest.getRsvp().answeredAt());
        }
    }

    public record InviteResponse(InviteStatus status, String link, Instant sentAt, String guestMessage) {

        public static InviteResponse of(Invite invite, String link) {
            return new InviteResponse(
                    invite.getStatus(), invite.isCancelled() ? null : link, invite.getSentAt(), invite.getGuestMessage());
        }
    }

    public record FamilyResponse(
            UUID id, String name, String contactEmail, String contactPhone,
            List<GuestResponse> guests, InviteResponse invite) {

        static FamilyResponse of(Family family, InviteResponse invite) {
            return new FamilyResponse(
                    family.getId(), family.getName(), family.getContactEmail(), family.getContactPhone(),
                    family.getGuests().stream().map(GuestResponse::of).toList(), invite);
        }
    }

    public record SummaryResponse(
            long families, long guests, long confirmed, long rejected, long pending,
            long confirmedAdults, long confirmedChildren, long confirmedBabies) {
    }
}
