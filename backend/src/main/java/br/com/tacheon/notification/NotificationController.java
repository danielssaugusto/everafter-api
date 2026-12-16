package br.com.tacheon.notification;

import br.com.tacheon.notification.NotificationService.NotificationResponse;
import br.com.tacheon.security.CurrentUserId;
import br.com.tacheon.shared.web.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    public record UnreadCount(long unread) {
    }

    @GetMapping
    PageResponse<NotificationResponse> list(
            @CurrentUserId UUID userId, @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page) {
        return notificationService.list(userId, page);
    }

    @GetMapping("/unread-count")
    UnreadCount countUnread(@CurrentUserId UUID userId) {
        return new UnreadCount(notificationService.countUnread(userId));
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markAllAsRead(@CurrentUserId UUID userId) {
        notificationService.markAllAsRead(userId);
    }
}
