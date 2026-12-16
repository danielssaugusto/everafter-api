package br.com.tacheon.security;

import br.com.tacheon.account.User;
import br.com.tacheon.account.UserRepository;
import br.com.tacheon.audit.AuditService;
import br.com.tacheon.audit.AuditType;
import br.com.tacheon.shared.config.EverAfterProperties;
import br.com.tacheon.shared.error.BusinessException;
import br.com.tacheon.shared.error.ErrorCode;
import br.com.tacheon.shared.validation.EmailAddress;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
public class AuthenticationService {

    private final UserRepository userRepository;
    private final RefreshTokenService refreshTokenService;
    private final AccessTokenService accessTokenService;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final EverAfterProperties.Security settings;
    private final Clock clock;
    /** Comparado quando a conta não existe, para que os dois casos levem o mesmo tempo. */
    private final String decoyHash;

    public AuthenticationService(
            UserRepository userRepository,
            RefreshTokenService refreshTokenService,
            AccessTokenService accessTokenService,
            PasswordEncoder passwordEncoder,
            AuditService auditService,
            EverAfterProperties properties,
            Clock clock) {
        this.userRepository = userRepository;
        this.refreshTokenService = refreshTokenService;
        this.accessTokenService = accessTokenService;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.settings = properties.security();
        this.clock = clock;
        this.decoyHash = passwordEncoder.encode("conta-inexistente");
    }

    public record Session(User user, String accessToken, String refreshToken) {
    }

    /** Não faz rollback na falha, porque o contador de tentativas precisa ser gravado. */
    @Transactional(noRollbackFor = BusinessException.class)
    public Session login(String rawEmail, String password) {
        User user = userRepository.findByEmailForUpdate(EmailAddress.Format.normalize(rawEmail)).orElse(null);
        boolean passwordMatches = passwordEncoder.matches(password, user == null ? decoyHash : user.getPasswordHash());
        Instant now = clock.instant();

        if (user == null || !user.isActive() || user.isLocked(now)) {
            auditService.record(AuditType.LOGIN_FAILED, user == null ? null : user.getId());
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        if (!passwordMatches) {
            registerFailure(user, now);
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        if (!user.isEmailVerified()) {
            throw new BusinessException(ErrorCode.EMAIL_NOT_VERIFIED);
        }
        user.unlock();
        auditService.record(AuditType.LOGIN_SUCCEEDED, user.getId());
        return new Session(user, accessTokenService.issue(user), refreshTokenService.startSession(user));
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public Session refresh(String rawRefreshToken) {
        RefreshTokenService.Rotation rotation = refreshTokenService.rotate(rawRefreshToken);
        User user = rotation.user();
        return new Session(user, accessTokenService.issue(user), rotation.newToken());
    }

    public void logout(String rawRefreshToken) {
        refreshTokenService.endSession(rawRefreshToken);
    }

    private void registerFailure(User user, Instant now) {
        boolean locked = user.registerFailedLogin(settings.maxFailedLogins(), settings.lockDuration(), now);
        auditService.record(locked ? AuditType.ACCOUNT_LOCKED : AuditType.LOGIN_FAILED, user.getId());
    }
}
