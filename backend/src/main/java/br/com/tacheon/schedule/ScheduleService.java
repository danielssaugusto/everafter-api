package br.com.tacheon.schedule;

import br.com.tacheon.shared.error.BusinessException;
import br.com.tacheon.shared.error.ErrorCode;
import br.com.tacheon.shared.validation.PlainText;
import br.com.tacheon.shared.web.Texts;
import br.com.tacheon.wedding.Wedding;
import br.com.tacheon.wedding.WeddingAccess;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** Programação do dia, exibida também no convite. */
@Service
@RequiredArgsConstructor
public class ScheduleService {

    private static final int MAX_ITEMS = 50;

    private final ScheduleRepository scheduleRepository;
    private final WeddingAccess weddingAccess;

    public record ScheduleRequest(
            @NotNull(message = "Informe o horário") LocalTime startsAt,
            @NotBlank(message = "Informe o que vai acontecer") @Size(max = 100, message = "Use até 100 caracteres") @PlainText String title,
            @Size(max = 300, message = "Use até 300 caracteres") @PlainText String description) {
    }

    public record ScheduleResponse(UUID id, LocalTime startsAt, String title, String description) {

        static ScheduleResponse of(ScheduleItem item) {
            return new ScheduleResponse(item.getId(), item.getStartsAt(), item.getTitle(), item.getDescription());
        }
    }

    @Transactional(readOnly = true)
    public List<ScheduleResponse> list(UUID weddingId, UUID userId) {
        weddingAccess.requireMember(weddingId, userId);
        return listForInvite(weddingId);
    }

    /** Sem checagem de participação: só deve ser chamado depois de validar o token do convite. */
    @Transactional(readOnly = true)
    public List<ScheduleResponse> listForInvite(UUID weddingId) {
        return scheduleRepository.findByWeddingIdOrderByStartsAtAscCreatedAtAsc(weddingId).stream()
                .map(ScheduleResponse::of)
                .toList();
    }

    @Transactional
    public ScheduleResponse create(UUID weddingId, UUID userId, ScheduleRequest request) {
        Wedding wedding = weddingAccess.requireMember(weddingId, userId).getWedding();
        if (scheduleRepository.countByWeddingId(weddingId) >= MAX_ITEMS) {
            throw new BusinessException(ErrorCode.LIMIT_REACHED);
        }
        return ScheduleResponse.of(scheduleRepository.save(new ScheduleItem(
                wedding, request.startsAt(), request.title().strip(), Texts.blankToNull(request.description()))));
    }

    @Transactional
    public ScheduleResponse update(UUID weddingId, UUID itemId, UUID userId, ScheduleRequest request) {
        ScheduleItem item = require(weddingId, itemId, userId);
        item.update(request.startsAt(), request.title().strip(), Texts.blankToNull(request.description()));
        return ScheduleResponse.of(item);
    }

    @Transactional
    public void delete(UUID weddingId, UUID itemId, UUID userId) {
        scheduleRepository.delete(require(weddingId, itemId, userId));
    }

    private ScheduleItem require(UUID weddingId, UUID itemId, UUID userId) {
        weddingAccess.requireMember(weddingId, userId);
        return scheduleRepository.findByIdAndWeddingId(itemId, weddingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }
}
