package br.com.tacheon.account;

import java.time.Duration;

public enum TokenPurpose {

    EMAIL_VERIFICATION(Duration.ofHours(24)),
    PASSWORD_RESET(Duration.ofMinutes(30));

    private final Duration timeToLive;

    TokenPurpose(Duration timeToLive) {
        this.timeToLive = timeToLive;
    }

    public Duration timeToLive() {
        return timeToLive;
    }
}
