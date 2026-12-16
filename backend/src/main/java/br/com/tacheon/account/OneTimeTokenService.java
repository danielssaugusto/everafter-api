package br.com.tacheon.account;

import br.com.tacheon.shared.crypto.Tokens;
import br.com.tacheon.shared.error.BusinessException;
import br.com.tacheon.shared.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/** Links de uso único enviados por e-mail. Emitir um novo invalida o anterior. */
@Service
@RequiredArgsConstructor
public class OneTimeTokenService {

    private final OneTimeTokenRepository repository;
    private final Clock clock;

    @Transactional
    public String issue(User user, TokenPurpose purpose) {
        repository.deleteByUserAndPurpose(user, purpose);
        String token = Tokens.generate();
        repository.save(new OneTimeToken(
                user, purpose, Tokens.hash(token), clock.instant().plus(purpose.timeToLive())));
        return token;
    }

    @Transactional
    public User consume(String token, TokenPurpose purpose) {
        OneTimeToken stored = repository.findByTokenHashAndPurpose(Tokens.hash(token), purpose)
                .filter(candidate -> clock.instant().isBefore(candidate.getExpiresAt()))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_LINK));
        repository.delete(stored);
        return stored.getUser();
    }
}
