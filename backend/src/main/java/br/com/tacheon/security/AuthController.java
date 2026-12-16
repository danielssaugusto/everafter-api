package br.com.tacheon.security;

import br.com.tacheon.account.AccountDtos.EmailRequest;
import br.com.tacheon.account.AccountDtos.LoginRequest;
import br.com.tacheon.account.AccountDtos.RegisterRequest;
import br.com.tacheon.account.AccountDtos.ResetPasswordRequest;
import br.com.tacheon.account.AccountDtos.SessionResponse;
import br.com.tacheon.account.AccountDtos.TokenRequest;
import br.com.tacheon.account.AccountDtos.UserResponse;
import br.com.tacheon.account.PasswordService;
import br.com.tacheon.account.RegistrationService;
import br.com.tacheon.security.AuthenticationService.Session;
import br.com.tacheon.shared.config.EverAfterProperties;
import br.com.tacheon.shared.error.BusinessException;
import br.com.tacheon.shared.error.ErrorCode;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    /**
     * Exigido nas rotas que usam cookie. Outro site não consegue enviá-lo sem uma liberação de CORS,
     * que não existe. É a segunda barreira contra CSRF, além do SameSite=Strict.
     */
    private static final String CSRF_HEADER = "X-Requested-With=EverAfter";

    private final RegistrationService registrationService;
    private final AuthenticationService authenticationService;
    private final PasswordService passwordService;
    private final RefreshCookie refreshCookie;
    private final EverAfterProperties properties;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void register(@Valid @RequestBody RegisterRequest request) {
        registrationService.register(request);
    }

    @PostMapping("/verification-email")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void resendVerification(@Valid @RequestBody EmailRequest request) {
        registrationService.resendVerification(request.email());
    }

    @PostMapping("/verify-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verifyEmail(@Valid @RequestBody TokenRequest request) {
        registrationService.verifyEmail(request.token());
    }

    @PostMapping("/login")
    ResponseEntity<SessionResponse> login(@Valid @RequestBody LoginRequest request) {
        return respond(authenticationService.login(request.email(), request.password()));
    }

    @PostMapping(value = "/refresh", headers = CSRF_HEADER)
    ResponseEntity<SessionResponse> refresh(
            @CookieValue(name = RefreshCookie.NAME, required = false) String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_SESSION);
        }
        return respond(authenticationService.refresh(refreshToken));
    }

    @PostMapping(value = "/logout", headers = CSRF_HEADER)
    ResponseEntity<Void> logout(@CookieValue(name = RefreshCookie.NAME, required = false) String refreshToken) {
        if (refreshToken != null && !refreshToken.isBlank()) {
            authenticationService.logout(refreshToken);
        }
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, refreshCookie.clear()).build();
    }

    @PostMapping("/password-reset/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void requestPasswordReset(@Valid @RequestBody EmailRequest request) {
        passwordService.requestReset(request.email());
    }

    @PostMapping("/password-reset/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void confirmPasswordReset(@Valid @RequestBody ResetPasswordRequest request) {
        passwordService.reset(request.token(), request.newPassword());
    }

    private ResponseEntity<SessionResponse> respond(Session session) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie.create(session.refreshToken()))
                .body(new SessionResponse(
                        session.accessToken(),
                        properties.security().accessTokenTtl().toSeconds(),
                        UserResponse.of(session.user())));
    }
}
