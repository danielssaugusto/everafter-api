package br.com.tacheon.invite;

import br.com.tacheon.guest.GuestDtos.InviteResponse;
import br.com.tacheon.security.CurrentUserId;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/weddings/{weddingId}/families/{familyId}/invite")
@RequiredArgsConstructor
public class InviteController {

    private final InviteService inviteService;

    @PostMapping("/send-email")
    InviteResponse sendByEmail(@PathVariable UUID weddingId, @PathVariable UUID familyId, @CurrentUserId UUID userId) {
        return inviteService.sendByEmail(weddingId, familyId, userId);
    }

    @PostMapping("/mark-sent")
    InviteResponse markAsSent(@PathVariable UUID weddingId, @PathVariable UUID familyId, @CurrentUserId UUID userId) {
        return inviteService.markAsSent(weddingId, familyId, userId);
    }

    @PostMapping("/regenerate")
    InviteResponse regenerate(@PathVariable UUID weddingId, @PathVariable UUID familyId, @CurrentUserId UUID userId) {
        return inviteService.regenerate(weddingId, familyId, userId);
    }

    @PostMapping("/cancel")
    InviteResponse cancel(@PathVariable UUID weddingId, @PathVariable UUID familyId, @CurrentUserId UUID userId) {
        return inviteService.cancel(weddingId, familyId, userId);
    }
}
