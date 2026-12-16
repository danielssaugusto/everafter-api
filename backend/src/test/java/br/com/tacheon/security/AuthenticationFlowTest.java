package br.com.tacheon.security;

import br.com.tacheon.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthenticationFlowTest extends IntegrationTest {

    private ResultActions refresh(Cookie refreshCookie) throws Exception {
        return mvc.perform(post("/api/v1/auth/refresh").cookie(refreshCookie).header("X-Requested-With", "EverAfter"));
    }

    @Test
    @DisplayName("só entra depois de confirmar o e-mail")
    void loginRequiresVerifiedEmail() throws Exception {
        String email = newEmail();
        register(email);

        login(email, PASSWORD).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("EMAIL_NOT_VERIFIED"));

        postJson("/api/v1/auth/verify-email", "{\"token\": \"" + sentEmails.lastTokenTo(email) + "\"}")
                .andExpect(status().isNoContent());
        login(email, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(cookie().httpOnly("everafter_refresh", true))
                .andExpect(cookie().sameSite("everafter_refresh", "Strict"))
                .andExpect(cookie().secure("everafter_refresh", true));
    }

    @Test
    @DisplayName("cadastro com e-mail existente responde igual e avisa o dono por e-mail")
    void registrationDoesNotRevealAccounts() throws Exception {
        Session existing = newSession();

        register(existing.email());

        assertThat(sentEmails.lastTo(existing.email()).subject()).contains("já tem uma conta");
    }

    @Test
    @DisplayName("senha é gravada com Argon2id")
    void passwordIsHashed() throws Exception {
        Session session = newSession();

        String hash = jdbc.sql("SELECT password_hash FROM users WHERE email = ?").param(session.email())
                .query(String.class).single();

        assertThat(hash).startsWith("$argon2id$").doesNotContain(PASSWORD);
    }

    @Test
    @DisplayName("bloqueia a conta após tentativas seguidas, mesmo com a senha certa depois")
    void locksAccountAfterRepeatedFailures() throws Exception {
        String email = newSession().email();
        for (int attempt = 0; attempt < 3; attempt++) {
            login(email, "senha-errada").andExpect(status().isUnauthorized());
        }

        login(email, PASSWORD).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    @DisplayName("reusar um refresh token derruba a sessão inteira")
    void reusedRefreshTokenRevokesSession() throws Exception {
        Session session = newSession();
        var rotated = refresh(session.refreshCookie()).andExpect(status().isOk()).andReturn();
        Cookie newCookie = rotated.getResponse().getCookie("everafter_refresh");
        Session renewed = new Session(session.email(), read(rotated, "$.accessToken"), newCookie);
        Thread.sleep(5);

        refresh(session.refreshCookie()).andExpect(status().isUnauthorized());

        refresh(newCookie).andExpect(status().isUnauthorized());
        as(renewed, get("/api/v1/me")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("rotas com cookie exigem o cabeçalho anti-CSRF")
    void cookieRoutesRequireCustomHeader() throws Exception {
        Session session = newSession();

        mvc.perform(post("/api/v1/auth/refresh").cookie(session.refreshCookie())).andExpect(status().is4xxClientError());

        refresh(session.refreshCookie()).andExpect(status().isOk());
    }

    @Test
    @DisplayName("logout invalida o token de acesso na hora")
    void logoutIsImmediate() throws Exception {
        Session session = newSession();
        as(session, get("/api/v1/me")).andExpect(status().isOk());

        mvc.perform(post("/api/v1/auth/logout").cookie(session.refreshCookie()).header("X-Requested-With", "EverAfter"))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge("everafter_refresh", 0));

        as(session, get("/api/v1/me")).andExpect(status().isUnauthorized());
        refresh(session.refreshCookie()).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("redefinir a senha encerra sessões e o link só funciona uma vez")
    void passwordResetRevokesSessions() throws Exception {
        Session session = newSession();
        postJson("/api/v1/auth/password-reset/request", "{\"email\": \"" + session.email() + "\"}")
                .andExpect(status().isAccepted());
        String body = """
                {"token": "%s", "newPassword": "outra-flor-do-campo-7"}""".formatted(sentEmails.lastTokenTo(session.email()));

        postJson("/api/v1/auth/password-reset/confirm", body).andExpect(status().isNoContent());

        postJson("/api/v1/auth/password-reset/confirm", body).andExpect(status().isBadRequest());
        as(session, get("/api/v1/me")).andExpect(status().isUnauthorized());
        refresh(session.refreshCookie()).andExpect(status().isUnauthorized());
        login(session.email(), PASSWORD).andExpect(status().isUnauthorized());
        login(session.email(), "outra-flor-do-campo-7").andExpect(status().isOk());
    }

    @Test
    @DisplayName("trocar a senha exige a senha atual")
    void changePasswordRequiresCurrentOne() throws Exception {
        Session session = newSession();

        as(session, put("/api/v1/me/password"), """
                {"currentPassword": "chute", "newPassword": "outra-flor-do-campo-7"}""")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("WRONG_PASSWORD"));
    }

    @Test
    @DisplayName("recusa JWT adulterado ou com alg none")
    void rejectsForgedTokens() throws Exception {
        Session session = newSession();
        String[] parts = session.accessToken().split("\\.");
        String noneHeader = Base64.getUrlEncoder().withoutPadding().encodeToString("{\"alg\":\"none\"}".getBytes());
        String badSignature = parts[0] + "." + parts[1] + "." + "A".repeat(43);

        for (String forged : new String[]{noneHeader + "." + parts[1] + ".", badSignature, "lixo"}) {
            as(new Session(session.email(), forged, null), get("/api/v1/me")).andExpect(status().isUnauthorized());
        }
    }

    @Test
    @DisplayName("nega por padrão o que não é público")
    void deniesByDefault() throws Exception {
        mvc.perform(get("/api/v1/weddings")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/env")).andExpect(status().is4xxClientError());
        mvc.perform(get("/v3/api-docs")).andExpect(status().is4xxClientError());
    }
}
