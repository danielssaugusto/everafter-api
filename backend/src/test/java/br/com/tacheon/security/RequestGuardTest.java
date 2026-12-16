package br.com.tacheon.security;

import br.com.tacheon.support.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = "everafter.security.rate-limit.auth-per-minute=3")
class RequestGuardTest extends IntegrationTest {

    @Test
    @DisplayName("limita tentativas por endereço e recusa corpos grandes")
    void limitsRequests() throws Exception {
        for (int attempt = 0; attempt < 3; attempt++) {
            login("ninguem@exemplo.com", "qualquer").andExpect(status().isUnauthorized());
        }
        login("ninguem@exemplo.com", "qualquer")
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", "60"));

        mvc.perform(post("/api/v1/weddings").contentType(MediaType.APPLICATION_JSON).content("x".repeat(300_000)))
                .andExpect(status().isContentTooLarge());
    }
}
