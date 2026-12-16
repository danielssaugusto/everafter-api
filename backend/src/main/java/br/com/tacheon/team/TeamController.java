package br.com.tacheon.team;

import br.com.tacheon.security.CurrentUserId;
import br.com.tacheon.team.TeamDtos.AcceptInvitationRequest;
import br.com.tacheon.team.TeamDtos.AcceptedInvitation;
import br.com.tacheon.team.TeamDtos.InviteMemberRequest;
import br.com.tacheon.team.TeamDtos.TeamResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class TeamController {

    private final TeamService teamService;

    @GetMapping("/weddings/{weddingId}/team")
    TeamResponse get(@PathVariable UUID weddingId, @CurrentUserId UUID userId) {
        return teamService.get(weddingId, userId);
    }

    @PostMapping("/weddings/{weddingId}/team/invitations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void invite(@PathVariable UUID weddingId, @CurrentUserId UUID userId,
                @Valid @RequestBody InviteMemberRequest request) {
        teamService.invite(weddingId, userId, request);
    }

    @DeleteMapping("/weddings/{weddingId}/team/invitations/{invitationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void cancelInvitation(@PathVariable UUID weddingId, @PathVariable UUID invitationId, @CurrentUserId UUID userId) {
        teamService.cancelInvitation(weddingId, invitationId, userId);
    }

    @DeleteMapping("/weddings/{weddingId}/team/{memberId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeMember(@PathVariable UUID weddingId, @PathVariable UUID memberId, @CurrentUserId UUID userId) {
        teamService.removeMember(weddingId, memberId, userId);
    }

    @PostMapping("/team-invitations/accept")
    AcceptedInvitation accept(@CurrentUserId UUID userId, @Valid @RequestBody AcceptInvitationRequest request) {
        return teamService.accept(userId, request.token());
    }
}
