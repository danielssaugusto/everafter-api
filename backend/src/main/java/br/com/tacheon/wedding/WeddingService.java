package br.com.tacheon.wedding;

import br.com.tacheon.account.UserRepository;
import br.com.tacheon.audit.AuditService;
import br.com.tacheon.audit.AuditType;
import br.com.tacheon.notification.NotificationService;
import br.com.tacheon.notification.NotificationType;
import br.com.tacheon.shared.error.BusinessException;
import br.com.tacheon.shared.error.ErrorCode;
import br.com.tacheon.wedding.WeddingDtos.CreateWeddingRequest;
import br.com.tacheon.wedding.WeddingDtos.UpdateWeddingRequest;
import br.com.tacheon.wedding.WeddingDtos.WeddingResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WeddingService {

    private static final int MAX_WEDDINGS_PER_USER = 50;

    private final WeddingRepository weddingRepository;
    private final WeddingParticipationRepository participationRepository;
    private final UserRepository userRepository;
    private final WeddingAccess weddingAccess;
    private final NotificationService notificationService;
    private final AuditService auditService;

    @Transactional(readOnly = true)
    public List<WeddingResponse> list(UUID userId) {
        return participationRepository.findByUser(userId).stream().map(WeddingResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public List<String> titlesOf(UUID userId) {
        return participationRepository.findByUser(userId).stream()
                .map(participation -> participation.getWedding().getTitle())
                .toList();
    }

    @Transactional(readOnly = true)
    public WeddingResponse get(UUID weddingId, UUID userId) {
        return WeddingResponse.of(weddingAccess.requireMember(weddingId, userId));
    }

    @Transactional
    public WeddingResponse create(UUID userId, CreateWeddingRequest request) {
        if (participationRepository.countByUserId(userId) >= MAX_WEDDINGS_PER_USER) {
            throw new BusinessException(ErrorCode.LIMIT_REACHED);
        }
        Wedding wedding = weddingRepository.save(new Wedding(request.toDetails()));
        WeddingParticipation owner = participationRepository.save(
                WeddingParticipation.owner(wedding, userRepository.getReferenceById(userId), request.role()));
        auditService.record(AuditType.WEDDING_CREATED, userId, wedding.getId());
        return WeddingResponse.of(owner);
    }

    @Transactional
    public WeddingResponse update(UUID weddingId, UUID userId, UpdateWeddingRequest request) {
        WeddingParticipation participation = weddingAccess.requireAdmin(weddingId, userId);
        participation.getWedding().update(request.toDetails());
        notificationService.notifyTeam(participation.getWedding(), userId, NotificationType.WEDDING,
                "Dados do casamento atualizados", "Confira as novas informações de \"" + request.title().strip() + "\".");
        return WeddingResponse.of(participation);
    }

    @Transactional
    public void delete(UUID weddingId, UUID userId) {
        WeddingParticipation participation = weddingAccess.requireMember(weddingId, userId);
        if (!participation.isOwner()) {
            throw new BusinessException(ErrorCode.ACCESS_DENIED);
        }
        weddingRepository.delete(participation.getWedding());
        auditService.record(AuditType.WEDDING_DELETED, userId, weddingId);
    }

    /** Ao excluir a conta: casamentos sem mais ninguém são apagados; os demais ganham um novo dono. */
    @Transactional
    public void releaseWeddingsOf(UUID userId) {
        for (WeddingParticipation leaving : participationRepository.findByUser(userId)) {
            Wedding wedding = leaving.getWedding();
            List<WeddingParticipation> remaining = participationRepository.findTeam(wedding.getId()).stream()
                    .filter(member -> !member.equals(leaving))
                    .toList();
            participationRepository.delete(leaving);
            participationRepository.flush(); // libera o índice de dono único antes da transferência
            if (remaining.isEmpty()) {
                weddingRepository.delete(wedding);
            } else if (leaving.isOwner()) {
                nextOwner(remaining).becomeOwner();
            }
        }
    }

    private static WeddingParticipation nextOwner(List<WeddingParticipation> oldestFirst) {
        return oldestFirst.stream()
                .min(Comparator.comparing(member -> !member.getRole().isCouple()))
                .orElseThrow();
    }
}
