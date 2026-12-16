package br.com.tacheon.guest;

import br.com.tacheon.guest.GuestDtos.FamilyRequest;
import br.com.tacheon.guest.GuestDtos.FamilyResponse;
import br.com.tacheon.guest.GuestDtos.SummaryResponse;
import br.com.tacheon.security.CurrentUserId;
import br.com.tacheon.shared.web.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/weddings/{weddingId}")
@RequiredArgsConstructor
public class FamilyController {

    private static final int PAGE_SIZE = 20;

    private final FamilyService familyService;
    private final GuestCsvExporter guestCsvExporter;

    @GetMapping("/summary")
    SummaryResponse summary(@PathVariable UUID weddingId, @CurrentUserId UUID userId) {
        return familyService.summarize(weddingId, userId);
    }

    @GetMapping("/families")
    PageResponse<FamilyResponse> search(
            @PathVariable UUID weddingId,
            @CurrentUserId UUID userId,
            @RequestParam(defaultValue = "") @Size(max = 100) String search,
            @RequestParam(required = false) RsvpStatus status,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page) {
        return familyService.search(weddingId, userId, search, status, PageRequest.of(page, PAGE_SIZE));
    }

    @PostMapping("/families")
    @ResponseStatus(HttpStatus.CREATED)
    FamilyResponse create(@PathVariable UUID weddingId, @CurrentUserId UUID userId,
                          @Valid @RequestBody FamilyRequest request) {
        return familyService.create(weddingId, userId, request);
    }

    @PutMapping("/families/{familyId}")
    FamilyResponse update(@PathVariable UUID weddingId, @PathVariable UUID familyId, @CurrentUserId UUID userId,
                          @Valid @RequestBody FamilyRequest request) {
        return familyService.update(weddingId, familyId, userId, request);
    }

    @DeleteMapping("/families/{familyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID weddingId, @PathVariable UUID familyId, @CurrentUserId UUID userId) {
        familyService.delete(weddingId, familyId, userId);
    }

    @GetMapping("/guests.csv")
    ResponseEntity<byte[]> export(@PathVariable UUID weddingId, @CurrentUserId UUID userId) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "text/csv; charset=UTF-8")
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"convidados.csv\"")
                .body(guestCsvExporter.export(weddingId, userId).getBytes(StandardCharsets.UTF_8));
    }
}
