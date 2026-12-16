package br.com.tacheon.notification;

import br.com.tacheon.shared.web.PageResponse;
import br.com.tacheon.wedding.Wedding;
import br.com.tacheon.wedding.WeddingParticipationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final int PAGE_SIZE = 20;

    private final NotificationRepository notificationRepository;
    private final WeddingParticipationRepository participationRepository;
    private final Clock clock;

    public record NotificationResponse(
            UUID id, UUID weddingId, NotificationType type, String title, String message, boolean read, Instant createdAt) {

        static NotificationResponse of(Notification notification) {
            Wedding wedding = notification.getWedding();
            return new NotificationResponse(
                    notification.getId(), wedding == null ? null : wedding.getId(), notification.getType(),
                    notification.getTitle(), notification.getMessage(), notification.getReadAt() != null,
                    notification.getCreatedAt());
        }
    }

    /** @param actorId quem causou o aviso e por isso não o recebe; {@code null} quando foi um convidado */
    @Transactional
    public void notifyTeam(Wedding wedding, UUID actorId, NotificationType type, String title, String message) {
        List<Notification> notifications = participationRepository.findTeam(wedding.getId()).stream()
                .filter(member -> !member.getUser().getId().equals(actorId))
                .map(member -> new Notification(member.getUser(), wedding, type, title, message))
                .toList();
        notificationRepository.saveAll(notifications);
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(UUID userId, int page) {
        Page<Notification> result = notificationRepository
                .findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, PAGE_SIZE));
        return PageResponse.of(result, result.map(NotificationResponse::of).getContent());
    }

    @Transactional(readOnly = true)
    public long countUnread(UUID userId) {
        return notificationRepository.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public void markAllAsRead(UUID userId) {
        notificationRepository.markAllAsRead(userId, clock.instant());
    }
}
