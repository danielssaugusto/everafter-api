package br.com.tacheon.schedule;

import br.com.tacheon.schedule.ScheduleService.ScheduleRequest;
import br.com.tacheon.schedule.ScheduleService.ScheduleResponse;
import br.com.tacheon.security.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/weddings/{weddingId}/schedule")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

    @GetMapping
    List<ScheduleResponse> list(@PathVariable UUID weddingId, @CurrentUserId UUID userId) {
        return scheduleService.list(weddingId, userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ScheduleResponse create(@PathVariable UUID weddingId, @CurrentUserId UUID userId,
                            @Valid @RequestBody ScheduleRequest request) {
        return scheduleService.create(weddingId, userId, request);
    }

    @PutMapping("/{itemId}")
    ScheduleResponse update(@PathVariable UUID weddingId, @PathVariable UUID itemId, @CurrentUserId UUID userId,
                            @Valid @RequestBody ScheduleRequest request) {
        return scheduleService.update(weddingId, itemId, userId, request);
    }

    @DeleteMapping("/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID weddingId, @PathVariable UUID itemId, @CurrentUserId UUID userId) {
        scheduleService.delete(weddingId, itemId, userId);
    }
}
