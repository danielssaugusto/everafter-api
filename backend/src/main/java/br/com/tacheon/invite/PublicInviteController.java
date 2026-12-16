package br.com.tacheon.invite;

import br.com.tacheon.invite.PublicInviteDtos.PublicInviteResponse;
import br.com.tacheon.invite.PublicInviteDtos.RsvpRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** O token vai em um cabeçalho, e não na URL, para não ficar gravado em logs de acesso. */
@RestController
@RequestMapping("/api/v1/public/invite")
@RequiredArgsConstructor
public class PublicInviteController {

    private static final String TOKEN_HEADER = "X-Invite-Token";

    private final PublicInviteService publicInviteService;

    @GetMapping
    PublicInviteResponse view(@RequestHeader(TOKEN_HEADER) @NotBlank @Size(max = 100) String token) {
        return publicInviteService.view(token);
    }

    @PutMapping("/rsvp")
    PublicInviteResponse answer(@RequestHeader(TOKEN_HEADER) @NotBlank @Size(max = 100) String token,
                                @Valid @RequestBody RsvpRequest request) {
        return publicInviteService.answer(token, request);
    }
}
