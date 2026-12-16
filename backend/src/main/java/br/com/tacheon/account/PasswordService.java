package br.com.tacheon.account;

import br.com.tacheon.audit.AuditService;
import br.com.tacheon.audit.AuditType;
import br.com.tacheon.email.EmailTemplates;
import br.com.tacheon.security.RefreshTokenService;
import br.com.tacheon.shared.error.BusinessException;
import br.com.tacheon.shared.error.ErrorCode;
import br.com.tacheon.shared.validation.EmailAddress;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

/** Troca e recuperação de senha. Qualquer mudança encerra todas as sessões abertas. */
@Service
@RequiredArgsConstructor
public class PasswordService {

    private final UserRepository userRepository;
    private final OneTimeTokenService tokenService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final EmailTemplates emailTemplates;
    private final ApplicationEventPublisher events;
    private final AuditService auditService;
    private final Clock clock;

    @Transactional
    public void requestReset(String email) {
        userRepository.findByEmail(EmailAddress.Format.normalize(email))
                .filter(User::isActive)
                .ifPresent(user -> {
                    String token = tokenService.issue(user, TokenPurpose.PASSWORD_RESET);
                    events.publishEvent(emailTemplates.resetPassword(user.getEmail(), user.getName(), token));
                });
    }

    @Transactional
    public void reset(String token, String newPassword) {
        User user = tokenService.consume(token, TokenPurpose.PASSWORD_RESET);
        user.verifyEmail(clock.instant()); // abrir o link prova o acesso à caixa de entrada
        applyNewPassword(user, newPassword, AuditType.PASSWORD_RESET);
    }

    @Transactional
    public void change(UUID userId, String currentPassword, String newPassword) {
        User user = requireWithPassword(userId, currentPassword);
        applyNewPassword(user, newPassword, AuditType.PASSWORD_CHANGED);
    }

    /** Reautentica antes de uma ação sensível. */
    @Transactional(readOnly = true)
    public User requireWithPassword(UUID userId, String password) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_SESSION));
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.WRONG_PASSWORD);
        }
        return user;
    }

    private void applyNewPassword(User user, String newPassword, AuditType auditType) {
        user.changePassword(passwordEncoder.encode(newPassword));
        refreshTokenService.revokeAll(user);
        auditService.record(auditType, user.getId());
        events.publishEvent(emailTemplates.passwordChanged(user.getEmail(), user.getName()));
    }
}
