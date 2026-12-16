package br.com.tacheon.wedding;

import br.com.tacheon.security.CurrentUserId;
import br.com.tacheon.wedding.WeddingDtos.CreateWeddingRequest;
import br.com.tacheon.wedding.WeddingDtos.UpdateWeddingRequest;
import br.com.tacheon.wedding.WeddingDtos.WeddingResponse;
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
@RequestMapping("/api/v1/weddings")
@RequiredArgsConstructor
public class WeddingController {

    private final WeddingService weddingService;

    @GetMapping
    List<WeddingResponse> list(@CurrentUserId UUID userId) {
        return weddingService.list(userId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    WeddingResponse create(@CurrentUserId UUID userId, @Valid @RequestBody CreateWeddingRequest request) {
        return weddingService.create(userId, request);
    }

    @GetMapping("/{weddingId}")
    WeddingResponse get(@PathVariable UUID weddingId, @CurrentUserId UUID userId) {
        return weddingService.get(weddingId, userId);
    }

    @PutMapping("/{weddingId}")
    WeddingResponse update(@PathVariable UUID weddingId, @CurrentUserId UUID userId,
                           @Valid @RequestBody UpdateWeddingRequest request) {
        return weddingService.update(weddingId, userId, request);
    }

    @DeleteMapping("/{weddingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID weddingId, @CurrentUserId UUID userId) {
        weddingService.delete(weddingId, userId);
    }
}
