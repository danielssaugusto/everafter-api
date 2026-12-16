package br.com.tacheon.security;

import br.com.tacheon.account.User;
import br.com.tacheon.audit.AuditService;
import br.com.tacheon.audit.AuditType;
import br.com.tacheon.shared.config.EverAfterProperties;
import br.com.tacheon.shared.crypto.Tokens;
import br.com.tacheon.shared.error.BusinessException;
import br.com.tacheon.shared.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/** Rotação de refresh tokens com detecção de reuso: um token roubado derruba a sessão inteira. */
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository repository;
    private final AuditService auditService;
    private final EverAfterProperties properties;
    private final Clock clock;

    public record Rotation(User user, String newToken) {
    }

    @Transactional
    public String startSession(User user) {
        return issue(user, UUID.randomUUID(), clock.instant().plus(properties.security().refreshTokenTtl()));
    }

    /** Não faz rollback na rejeição, porque a revogação por reuso precisa ser gravada. */
    @Transactional(noRollbackFor = BusinessException.class)
    public Rotation rotate(String rawToken) {
        Instant now = clock.instant();
        RefreshToken current = repository.findByTokenHash(Tokens.hash(rawToken))
                .filter(token -> token.isActive(now))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_SESSION));

        User user = current.getUser();
        if (current.isReplay(now, properties.security().refreshReuseGrace())) {
            user.invalidateAccessTokens();
            repository.revokeSession(current.getSessionId(), now);
            auditService.record(AuditType.REFRESH_TOKEN_REUSED, user.getId());
            throw new BusinessException(ErrorCode.INVALID_SESSION);
        }
        current.markUsed(now);
        // A sessão mantém o vencimento original: renovar não a torna eterna.
        return new Rotation(user, issue(user, current.getSessionId(), current.getExpiresAt()));
    }

    @Transactional
    public void endSession(String rawToken) {
        repository.findByTokenHash(Tokens.hash(rawToken)).ifPresent(token -> {
            User user = token.getUser();
            user.invalidateAccessTokens(); // outros aparelhos apenas renovam o acesso
            repository.revokeSession(token.getSessionId(), clock.instant());
            auditService.record(AuditType.LOGOUT, user.getId());
        });
    }

    @Transactional
    public void revokeAll(User user) {
        repository.revokeAll(user, clock.instant());
    }

    private String issue(User user, UUID sessionId, Instant expiresAt) {
        String token = Tokens.generate();
        repository.save(new RefreshToken(user, sessionId, Tokens.hash(token), expiresAt));
        return token;
    }
}
