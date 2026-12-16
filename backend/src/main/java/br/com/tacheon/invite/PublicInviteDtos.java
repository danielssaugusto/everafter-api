package br.com.tacheon.invite;

import br.com.tacheon.guest.AgeGroup;
import br.com.tacheon.guest.Guest;
import br.com.tacheon.guest.RsvpStatus;
import br.com.tacheon.schedule.ScheduleService.ScheduleResponse;
import br.com.tacheon.shared.validation.MultilineText;
import br.com.tacheon.shared.validation.PlainText;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** O que um convidado vê e envia. Não expõe contatos, equipe nem outras famílias. */
public final class PublicInviteDtos {

    private PublicInviteDtos() {
    }

    public record InvitedGuest(UUID id, String name, AgeGroup ageGroup, RsvpStatus status, String dietaryNotes) {

        static InvitedGuest of(Guest guest) {
            return new InvitedGuest(guest.getId(), guest.getName(), guest.getAgeGroup(),
                    guest.getRsvp().status(), guest.getRsvp().dietaryNotes());
        }
    }

    public record PublicInviteResponse(
            String weddingTitle,
            LocalDate eventDate,
            LocalTime eventTime,
            String venue,
            String address,
            String welcomeText,
            LocalDate rsvpDeadline,
            boolean rsvpOpen,
            String familyName,
            String guestMessage,
            List<InvitedGuest> guests,
            List<ScheduleResponse> schedule) {
    }

    public record GuestAnswer(
            @NotNull UUID guestId,
            @NotNull(message = "Diga se esta pessoa vai") Boolean attending,
            @Size(max = 300, message = "Use até 300 caracteres") @PlainText String dietaryNotes) {
    }

    public record RsvpRequest(
            @NotEmpty @Size(max = 20) List<@NotNull @Valid GuestAnswer> answers,
            @Size(max = 500, message = "Use até 500 caracteres") @MultilineText String message) {
    }
}
