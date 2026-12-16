package br.com.tacheon.wedding;

import br.com.tacheon.shared.error.BusinessException;
import br.com.tacheon.shared.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Ponto único de autorização. Todo serviço que recebe um weddingId passa por aqui primeiro.
 * Quem não participa recebe 404, e não 403, para não descobrir quais casamentos existem.
 */
@Component
@RequiredArgsConstructor
public class WeddingAccess {

    private final WeddingParticipationRepository participationRepository;

    public WeddingParticipation requireMember(UUID weddingId, UUID userId) {
        return participationRepository.findMembership(weddingId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    public WeddingParticipation requireAdmin(UUID weddingId, UUID userId) {
        WeddingParticipation participation = requireMember(weddingId, userId);
        if (!participation.canAdminister()) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
        return participation;
    }
}
