package br.com.tacheon.team;

import br.com.tacheon.account.User;
import br.com.tacheon.account.UserRepository;
import br.com.tacheon.audit.AuditService;
import br.com.tacheon.audit.AuditType;
import br.com.tacheon.email.EmailTemplates;
import br.com.tacheon.notification.NotificationService;
import br.com.tacheon.notification.NotificationType;
import br.com.tacheon.shared.crypto.Tokens;
import br.com.tacheon.shared.error.BusinessException;
import br.com.tacheon.shared.error.ErrorCode;
import br.com.tacheon.shared.validation.EmailAddress;
import br.com.tacheon.team.TeamDtos.AcceptedInvitation;
import br.com.tacheon.team.TeamDtos.InviteMemberRequest;
import br.com.tacheon.team.TeamDtos.MemberResponse;
import br.com.tacheon.team.TeamDtos.PendingInvitationResponse;
import br.com.tacheon.team.TeamDtos.TeamResponse;
import br.com.tacheon.wedding.Wedding;
import br.com.tacheon.wedding.WeddingAccess;
import br.com.tacheon.wedding.WeddingParticipation;
import br.com.tacheon.wedding.WeddingParticipationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TeamService {

    private static final int MAX_TEAM_SIZE = 20;
    private static final Duration INVITATION_TTL = Duration.ofDays(7);

    private final TeamInvitationRepository invitationRepository;
    private final WeddingParticipationRepository participationRepository;
    private final UserRepository userRepository;
    private final WeddingAccess weddingAccess;
    private final NotificationService notificationService;
    private final EmailTemplates emailTemplates;
    private final ApplicationEventPublisher events;
    private final AuditService auditService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public TeamResponse get(UUID weddingId, UUID userId) {
        weddingAccess.requireMember(weddingId, userId);
        List<MemberResponse> members = participationRepository.findTeam(weddingId).stream()
                .map(member -> MemberResponse.of(member, userId))
                .toList();
        List<PendingInvitationResponse> pending = invitationRepository.findByWeddingIdOrderByCreatedAt(weddingId)
                .stream()
                .map(PendingInvitationResponse::of)
                .toList();
        return new TeamResponse(members, pending);
    }

    @Transactional
    public void invite(UUID weddingId, UUID userId, InviteMemberRequest request) {
        WeddingParticipation inviter = weddingAccess.requireAdmin(weddingId, userId);
        Wedding wedding = inviter.getWedding();
        String email = EmailAddress.Format.normalize(request.email());
        if (participationRepository.existsByWeddingIdAndUserEmail(weddingId, email)) {
            throw new BusinessException(ErrorCode.ALREADY_MEMBER);
        }
        TeamInvitation invitation = invitationRepository.findByWeddingIdAndEmail(weddingId, email)
                .orElseGet(() -> newInvitation(wedding, email));

        String token = Tokens.generate();
        invitation.renew(request.role(), Tokens.hash(token), clock.instant().plus(INVITATION_TTL));
        invitationRepository.save(invitation);
        events.publishEvent(emailTemplates.teamInvitation(
                email, inviter.getUser().getName(), wedding.getTitle(), token));
    }

    @Transactional
    public AcceptedInvitation accept(UUID userId, String token) {
        TeamInvitation invitation = invitationRepository.findByTokenHash(Tokens.hash(token))
                .filter(candidate -> clock.instant().isBefore(candidate.getExpiresAt()))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_LINK));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_SESSION));
        if (!invitation.getEmail().equals(user.getEmail())) {
            throw new BusinessException(ErrorCode.TEAM_INVITATION_OTHER_EMAIL);
        }
        Wedding wedding = invitation.getWedding();
        participationRepository.save(WeddingParticipation.member(wedding, user, invitation.getRole()));
        invitationRepository.delete(invitation);
        auditService.record(AuditType.TEAM_MEMBER_JOINED, userId, wedding.getId());
        notificationService.notifyTeam(wedding, userId, NotificationType.TEAM,
                "Nova pessoa na equipe", user.getName() + " agora ajuda a organizar \"" + wedding.getTitle() + "\".");
        return new AcceptedInvitation(wedding.getId());
    }

    @Transactional
    public void cancelInvitation(UUID weddingId, UUID invitationId, UUID userId) {
        weddingAccess.requireAdmin(weddingId, userId);
        invitationRepository.delete(invitationRepository.findByIdAndWeddingId(invitationId, weddingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND)));
    }

    /** Administradores removem qualquer pessoa, menos o dono; os demais só podem sair por conta própria. */
    @Transactional
    public void removeMember(UUID weddingId, UUID memberId, UUID userId) {
        WeddingParticipation requester = weddingAccess.requireMember(weddingId, userId);
        WeddingParticipation member = participationRepository.findByIdAndWeddingId(memberId, weddingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        if (!requester.canAdminister() && !requester.equals(member)) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
        if (member.isOwner()) {
            throw new BusinessException(ErrorCode.OWNER_CANNOT_LEAVE);
        }
        participationRepository.delete(member);
        auditService.record(AuditType.TEAM_MEMBER_REMOVED, member.getUser().getId(), weddingId);
    }

    private TeamInvitation newInvitation(Wedding wedding, String email) {
        long teamSize = participationRepository.countByWeddingId(wedding.getId())
                + invitationRepository.countByWeddingId(wedding.getId());
        if (teamSize >= MAX_TEAM_SIZE) {
            throw new BusinessException(ErrorCode.LIMIT_REACHED);
        }
        return new TeamInvitation(wedding, email);
    }
}
