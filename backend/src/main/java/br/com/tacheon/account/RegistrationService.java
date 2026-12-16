package br.com.tacheon.account;

import br.com.tacheon.account.AccountDtos.RegisterRequest;
import br.com.tacheon.audit.AuditService;
import br.com.tacheon.audit.AuditType;
import br.com.tacheon.email.EmailTemplates;
import br.com.tacheon.shared.validation.EmailAddress;
import br.com.tacheon.shared.web.Texts;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Optional;

/** Cadastro que não revela se um e-mail já existe: a resposta é sempre a mesma e o detalhe vai por e-mail. */
@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final UserRepository userRepository;
    private final OneTimeTokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final EmailTemplates emailTemplates;
    private final ApplicationEventPublisher events;
    private final AuditService auditService;
    private final Clock clock;

    @Transactional
    public void register(RegisterRequest request) {
        String email = EmailAddress.Format.normalize(request.email());
        String name = request.name().strip();
        String phone = Texts.blankToNull(request.phone());
        // Calculado sempre, para o tempo de resposta não denunciar contas existentes.
        String passwordHash = passwordEncoder.encode(request.password());

        Optional<User> existing = userRepository.findByEmailForUpdate(email);
        if (existing.filter(User::isEmailVerified).isPresent()) {
            events.publishEvent(emailTemplates.accountAlreadyExists(email, existing.get().getName()));
            return;
        }
        User user = existing.orElseGet(() -> createUser(name, email, passwordHash, phone));
        user.restartRegistration(name, passwordHash, phone);
        sendVerification(user);
    }

    @Transactional
    public void resendVerification(String email) {
        userRepository.findByEmail(EmailAddress.Format.normalize(email))
                .filter(user -> !user.isEmailVerified())
                .ifPresent(this::sendVerification);
    }

    @Transactional
    public void verifyEmail(String token) {
        User user = tokenService.consume(token, TokenPurpose.EMAIL_VERIFICATION);
        user.verifyEmail(clock.instant());
        auditService.record(AuditType.EMAIL_VERIFIED, user.getId());
    }

    private User createUser(String name, String email, String passwordHash, String phone) {
        User user = userRepository.save(new User(name, email, passwordHash, phone));
        auditService.record(AuditType.ACCOUNT_CREATED, user.getId());
        return user;
    }

    private void sendVerification(User user) {
        String token = tokenService.issue(user, TokenPurpose.EMAIL_VERIFICATION);
        events.publishEvent(emailTemplates.verifyEmail(user.getEmail(), user.getName(), token));
    }
}
