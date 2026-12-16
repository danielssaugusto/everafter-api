package br.com.tacheon.invite;

import br.com.tacheon.guest.Family;
import br.com.tacheon.guest.Guest;
import br.com.tacheon.guest.Rsvp;
import br.com.tacheon.guest.RsvpStatus;
import br.com.tacheon.invite.PublicInviteDtos.GuestAnswer;
import br.com.tacheon.invite.PublicInviteDtos.InvitedGuest;
import br.com.tacheon.invite.PublicInviteDtos.PublicInviteResponse;
import br.com.tacheon.invite.PublicInviteDtos.RsvpRequest;
import br.com.tacheon.notification.NotificationService;
import br.com.tacheon.notification.NotificationType;
import br.com.tacheon.schedule.ScheduleService;
import br.com.tacheon.shared.crypto.Tokens;
import br.com.tacheon.shared.error.BusinessException;
import br.com.tacheon.shared.error.ErrorCode;
import br.com.tacheon.shared.web.Texts;
import br.com.tacheon.wedding.Wedding;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Lado do convidado: quem tem o link vê o convite e responde, sem precisar de conta. */
@Service
@RequiredArgsConstructor
public class PublicInviteService {

    private final InviteRepository inviteRepository;
    private final ScheduleService scheduleService;
    private final NotificationService notificationService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PublicInviteResponse view(String token) {
        return respond(requireValid(inviteRepository.findByTokenHash(Tokens.hash(token))));
    }

    @Transactional
    public PublicInviteResponse answer(String token, RsvpRequest request) {
        Invite invite = requireValid(inviteRepository.findByTokenHashForUpdate(Tokens.hash(token)));
        Family family = invite.getFamily();
        if (!family.getWedding().acceptsRsvpOn(LocalDate.now(clock))) {
            throw new BusinessException(ErrorCode.RSVP_CLOSED);
        }
        Instant now = clock.instant();
        applyAnswers(family.getGuests(), request.answers(), now);
        invite.markAnswered(Texts.blankToNull(request.message()), now);
        notifyTeam(family);
        return respond(invite);
    }

    private static void applyAnswers(List<Guest> guests, List<GuestAnswer> answers, Instant now) {
        Map<UUID, GuestAnswer> answersByGuest = new HashMap<>();
        answers.forEach(answer -> answersByGuest.put(answer.guestId(), answer));
        boolean coversWholeFamily = answers.size() == guests.size()
                && guests.stream().allMatch(guest -> answersByGuest.containsKey(guest.getId()));
        if (!coversWholeFamily) {
            throw new BusinessException(ErrorCode.INVALID_GUESTS);
        }
        guests.forEach(guest -> guest.answer(toRsvp(answersByGuest.get(guest.getId()), now)));
    }

    private static Rsvp toRsvp(GuestAnswer answer, Instant now) {
        return Boolean.TRUE.equals(answer.attending())
                ? new Rsvp(RsvpStatus.CONFIRMED, Texts.blankToNull(answer.dietaryNotes()), now)
                : new Rsvp(RsvpStatus.REJECTED, null, now); // quem não vai não precisa ter restrição guardada
    }

    private void notifyTeam(Family family) {
        long confirmed = family.getGuests().stream()
                .filter(guest -> guest.getRsvp().status() == RsvpStatus.CONFIRMED)
                .count();
        notificationService.notifyTeam(family.getWedding(), null, NotificationType.RSVP,
                "Resposta de presença",
                "%s respondeu: %d de %d confirmados.".formatted(family.getName(), confirmed, family.getGuests().size()));
    }

    private static Invite requireValid(Optional<Invite> invite) {
        return invite.filter(candidate -> !candidate.isCancelled())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVITE_NOT_FOUND));
    }

    private PublicInviteResponse respond(Invite invite) {
        Family family = invite.getFamily();
        Wedding wedding = family.getWedding();
        return new PublicInviteResponse(
                wedding.getTitle(), wedding.getEventDate(), wedding.getEventTime(), wedding.getVenue(),
                wedding.getAddress(), wedding.getWelcomeText(), wedding.getRsvpDeadline(),
                wedding.acceptsRsvpOn(LocalDate.now(clock)), family.getName(), invite.getGuestMessage(),
                family.getGuests().stream().map(InvitedGuest::of).toList(),
                scheduleService.listForInvite(wedding.getId()));
    }
}
