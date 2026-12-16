package br.com.tacheon.account;

import br.com.tacheon.account.AccountDtos.PersonalDataExport;
import br.com.tacheon.account.AccountDtos.UpdateProfileRequest;
import br.com.tacheon.account.AccountDtos.UserResponse;
import br.com.tacheon.audit.AuditService;
import br.com.tacheon.audit.AuditType;
import br.com.tacheon.shared.error.BusinessException;
import br.com.tacheon.shared.error.ErrorCode;
import br.com.tacheon.shared.web.Texts;
import br.com.tacheon.wedding.WeddingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

/** Perfil e direitos do titular previstos na LGPD: acesso, portabilidade e eliminação. */
@Service
@RequiredArgsConstructor
public class AccountService {

    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final WeddingService weddingService;
    private final AuditService auditService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public UserResponse get(UUID userId) {
        return UserResponse.of(require(userId));
    }

    @Transactional
    public UserResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = require(userId);
        user.updateProfile(request.name().strip(), Texts.blankToNull(request.phone()));
        return UserResponse.of(user);
    }

    @Transactional
    public PersonalDataExport export(UUID userId) {
        User user = require(userId);
        auditService.record(AuditType.DATA_EXPORTED, userId);
        return new PersonalDataExport(
                clock.instant(), UserResponse.of(user), user.getCreatedAt(), weddingService.titlesOf(userId));
    }

    @Transactional
    public void delete(UUID userId, String password) {
        User user = passwordService.requireWithPassword(userId, password);
        weddingService.releaseWeddingsOf(userId);
        userRepository.delete(user);
        auditService.record(AuditType.ACCOUNT_DELETED, userId);
    }

    private User require(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_SESSION));
    }
}
