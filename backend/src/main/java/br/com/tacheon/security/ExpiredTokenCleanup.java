package br.com.tacheon.security;

import br.com.tacheon.account.OneTimeTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Component
@RequiredArgsConstructor
public class ExpiredTokenCleanup {

    private final RefreshTokenRepository refreshTokenRepository;
    private final OneTimeTokenRepository oneTimeTokenRepository;
    private final Clock clock;

    @Transactional
    @Scheduled(cron = "0 30 3 * * *")
    public void deleteExpiredTokens() {
        Instant now = clock.instant();
        refreshTokenRepository.deleteExpiredBefore(now);
        oneTimeTokenRepository.deleteExpiredBefore(now);
    }
}
