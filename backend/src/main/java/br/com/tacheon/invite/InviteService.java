package br.com.tacheon.invite;

import br.com.tacheon.email.EmailTemplates;
import br.com.tacheon.guest.Family;
import br.com.tacheon.guest.GuestDtos.InviteResponse;
import br.com.tacheon.shared.crypto.Tokens;
import br.com.tacheon.shared.error.BusinessException;
import br.com.tacheon.shared.error.ErrorCode;
import br.com.tacheon.wedding.Wedding;
import br.com.tacheon.wedding.WeddingAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Lado do casal: criar, compartilhar, trocar e cancelar convites. */
@Service
@RequiredArgsConstructor
public class InviteService {

    private final InviteRepository inviteRepository;
    private final InviteLinks inviteLinks;
    private final WeddingAccess weddingAccess;
    private final EmailTemplates emailTemplates;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Transactional
    public InviteResponse createFor(Family family) {
        Invite invite = new Invite(family);
        renewToken(invite);
        return respond(inviteRepository.save(invite));
    }

    @Transactional(readOnly = true)
    public InviteResponse describe(Family family) {
        return inviteRepository.findByFamilyId(family.getId()).map(this::respond).orElseThrow();
    }

    @Transactional(readOnly = true)
    public Map<UUID, InviteResponse> describeAll(List<Family> families) {
        List<UUID> familyIds = families.stream().map(Family::getId).toList();
        return inviteRepository.findByFamilyIdIn(familyIds).stream()
                .collect(Collectors.toMap(invite -> invite.getFamily().getId(), this::respond));
    }

    @Transactional
    public void deleteFor(Family family) {
        inviteRepository.findByFamilyId(family.getId()).ifPresent(inviteRepository::delete);
        inviteRepository.flush();
    }

    @Transactional
    public InviteResponse sendByEmail(UUID weddingId, UUID familyId, UUID userId) {
        Invite invite = requireShareable(weddingId, familyId, userId);
        Family family = invite.getFamily();
        if (family.getContactEmail() == null) {
            throw new BusinessException(ErrorCode.CONTACT_EMAIL_MISSING);
        }
        Wedding wedding = family.getWedding();
        events.publishEvent(emailTemplates.weddingInvite(
                family.getContactEmail(), family.getName(), wedding.getTitle(),
                wedding.getEventDate(), wedding.getRsvpDeadline(), inviteLinks.linkFor(invite)));
        invite.markSent(clock.instant());
        return respond(invite);
    }

    /** Para envios feitos fora da plataforma, como o WhatsApp. */
    @Transactional
    public InviteResponse markAsSent(UUID weddingId, UUID familyId, UUID userId) {
        Invite invite = requireShareable(weddingId, familyId, userId);
        invite.markSent(clock.instant());
        return respond(invite);
    }

    @Transactional
    public InviteResponse regenerate(UUID weddingId, UUID familyId, UUID userId) {
        Invite invite = require(weddingId, familyId, userId);
        renewToken(invite);
        return respond(invite);
    }

    @Transactional
    public InviteResponse cancel(UUID weddingId, UUID familyId, UUID userId) {
        Invite invite = require(weddingId, familyId, userId);
        invite.cancel();
        return respond(invite);
    }

    private Invite requireShareable(UUID weddingId, UUID familyId, UUID userId) {
        Invite invite = require(weddingId, familyId, userId);
        if (invite.isCancelled()) {
            throw new BusinessException(ErrorCode.INVITE_CANCELLED);
        }
        return invite;
    }

    private Invite require(UUID weddingId, UUID familyId, UUID userId) {
        weddingAccess.requireMember(weddingId, userId);
        return inviteRepository.findByFamily(familyId, weddingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private void renewToken(Invite invite) {
        int nextVersion = invite.getLinkVersion() + 1;
        invite.useToken(nextVersion, Tokens.hash(inviteLinks.tokenFor(invite, nextVersion)));
    }

    private InviteResponse respond(Invite invite) {
        return InviteResponse.of(invite, inviteLinks.linkFor(invite));
    }
}
