package br.com.tacheon.wedding;

import br.com.tacheon.shared.validation.MultilineText;
import br.com.tacheon.shared.validation.PlainText;
import br.com.tacheon.shared.web.Texts;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public final class WeddingDtos {

    private WeddingDtos() {
    }

    public record CreateWeddingRequest(
            @NotBlank(message = "Dê um nome ao casamento") @Size(max = 120, message = "Use até 120 caracteres") @PlainText String title,
            @NotNull(message = "Informe a data") @FutureOrPresent(message = "A data precisa ser hoje ou no futuro") LocalDate eventDate,
            @NotNull(message = "Informe o horário") LocalTime eventTime,
            @NotBlank(message = "Informe o local") @Size(max = 150, message = "Use até 150 caracteres") @PlainText String venue,
            @Size(max = 250, message = "Use até 250 caracteres") @PlainText String address,
            @Size(max = 1000, message = "Use até 1000 caracteres") @MultilineText String welcomeText,
            @NotNull(message = "Informe o prazo de confirmação") LocalDate rsvpDeadline,
            @NotNull(message = "Escolha seu papel") WeddingRole role) {

        WeddingDetails toDetails() {
            return details(title, eventDate, eventTime, venue, address, welcomeText, rsvpDeadline);
        }
    }

    /** Aceita datas passadas para permitir corrigir dados depois da festa. */
    public record UpdateWeddingRequest(
            @NotBlank(message = "Dê um nome ao casamento") @Size(max = 120, message = "Use até 120 caracteres") @PlainText String title,
            @NotNull(message = "Informe a data") LocalDate eventDate,
            @NotNull(message = "Informe o horário") LocalTime eventTime,
            @NotBlank(message = "Informe o local") @Size(max = 150, message = "Use até 150 caracteres") @PlainText String venue,
            @Size(max = 250, message = "Use até 250 caracteres") @PlainText String address,
            @Size(max = 1000, message = "Use até 1000 caracteres") @MultilineText String welcomeText,
            @NotNull(message = "Informe o prazo de confirmação") LocalDate rsvpDeadline) {

        WeddingDetails toDetails() {
            return details(title, eventDate, eventTime, venue, address, welcomeText, rsvpDeadline);
        }
    }

    public record WeddingResponse(
            UUID id,
            String title,
            LocalDate eventDate,
            LocalTime eventTime,
            String venue,
            String address,
            String welcomeText,
            LocalDate rsvpDeadline,
            WeddingRole myRole,
            boolean owner,
            boolean canAdminister) {

        static WeddingResponse of(WeddingParticipation participation) {
            Wedding wedding = participation.getWedding();
            return new WeddingResponse(
                    wedding.getId(), wedding.getTitle(), wedding.getEventDate(), wedding.getEventTime(),
                    wedding.getVenue(), wedding.getAddress(), wedding.getWelcomeText(), wedding.getRsvpDeadline(),
                    participation.getRole(), participation.isOwner(), participation.canAdminister());
        }
    }

    private static WeddingDetails details(
            String title, LocalDate eventDate, LocalTime eventTime, String venue,
            String address, String welcomeText, LocalDate rsvpDeadline) {
        return new WeddingDetails(title.strip(), eventDate, eventTime, venue.strip(),
                Texts.blankToNull(address), Texts.blankToNull(welcomeText), rsvpDeadline);
    }
}
