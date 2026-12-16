package br.com.tacheon.security;

import br.com.tacheon.shared.config.EverAfterProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** O refresh token vive só neste cookie HttpOnly: JavaScript não o lê e outros sites não o enviam. */
@Component
@RequiredArgsConstructor
public class RefreshCookie {

    public static final String NAME = "everafter_refresh";
    private static final String PATH = "/api/v1/auth";

    private final EverAfterProperties properties;

    public String create(String refreshToken) {
        return build(refreshToken, properties.security().refreshTokenTtl());
    }

    public String clear() {
        return build("", Duration.ZERO);
    }

    private String build(String value, Duration maxAge) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(properties.security().secureCookies())
                .sameSite("Strict")
                .path(PATH)
                .maxAge(maxAge)
                .build()
                .toString();
    }
}
