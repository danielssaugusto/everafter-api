package br.com.tacheon.team;

import br.com.tacheon.shared.validation.EmailAddress;
import br.com.tacheon.wedding.WeddingParticipation;
import br.com.tacheon.wedding.WeddingRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class TeamDtos {

    private TeamDtos() {
    }

    public record InviteMemberRequest(
            @NotBlank(message = "Informe o e-mail") @EmailAddress String email,
            @NotNull(message = "Escolha um papel") WeddingRole role) {
    }

    public record AcceptInvitationRequest(@NotBlank @Size(max = 100) String token) {
    }

    public record AcceptedInvitation(UUID weddingId) {
    }

    public record MemberResponse(UUID id, String name, String email, WeddingRole role, boolean owner, boolean me) {

        static MemberResponse of(WeddingParticipation member, UUID currentUserId) {
            return new MemberResponse(
                    member.getId(), member.getUser().getName(), member.getUser().getEmail(), member.getRole(),
                    member.isOwner(), member.getUser().getId().equals(currentUserId));
        }
    }

    public record PendingInvitationResponse(UUID id, String email, WeddingRole role, Instant expiresAt) {

        static PendingInvitationResponse of(TeamInvitation invitation) {
            return new PendingInvitationResponse(
                    invitation.getId(), invitation.getEmail(), invitation.getRole(), invitation.getExpiresAt());
        }
    }

    public record TeamResponse(List<MemberResponse> members, List<PendingInvitationResponse> pendingInvitations) {
    }
}
