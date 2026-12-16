package br.com.tacheon.wedding;

import br.com.tacheon.support.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WeddingAccessTest extends IntegrationTest {

    private record Call(HttpMethod method, String path, String body) {
    }

    @Test
    @DisplayName("quem não participa recebe 404 em todas as rotas do casamento")
    void outsidersSeeNothing() throws Exception {
        Session owner = newSession();
        Session outsider = newSession();
        String weddingId = createWedding(owner);
        String familyId = read(createFamily(owner, weddingId), "$.id");
        String base = "/api/v1/weddings/" + weddingId;
        String family = "{\"name\": \"X\", \"guests\": [{\"name\": \"Y\", \"ageGroup\": \"ADULT\"}]}";
        String scheduleItem = "{\"startsAt\": \"10:00\", \"title\": \"X\"}";
        String weddingBody = """
                {"title": "Invadido", "eventDate": "2030-01-01", "eventTime": "10:00", "venue": "X", "rsvpDeadline": "2029-01-01"}""";

        List<Call> calls = List.of(
                new Call(HttpMethod.GET, base, null),
                new Call(HttpMethod.PUT, base, weddingBody),
                new Call(HttpMethod.DELETE, base, null),
                new Call(HttpMethod.GET, base + "/summary", null),
                new Call(HttpMethod.GET, base + "/families", null),
                new Call(HttpMethod.POST, base + "/families", family),
                new Call(HttpMethod.PUT, base + "/families/" + familyId, family),
                new Call(HttpMethod.DELETE, base + "/families/" + familyId, null),
                new Call(HttpMethod.GET, base + "/guests.csv", null),
                new Call(HttpMethod.POST, base + "/families/" + familyId + "/invite/send-email", null),
                new Call(HttpMethod.POST, base + "/families/" + familyId + "/invite/mark-sent", null),
                new Call(HttpMethod.POST, base + "/families/" + familyId + "/invite/regenerate", null),
                new Call(HttpMethod.POST, base + "/families/" + familyId + "/invite/cancel", null),
                new Call(HttpMethod.GET, base + "/team", null),
                new Call(HttpMethod.POST, base + "/team/invitations", "{\"email\": \"a@b.com\", \"role\": \"BRIDE\"}"),
                new Call(HttpMethod.GET, base + "/schedule", null),
                new Call(HttpMethod.POST, base + "/schedule", scheduleItem));

        for (Call call : calls) {
            var request = request(call.method(), call.path());
            var result = call.body() == null ? as(outsider, request) : as(outsider, request, call.body());
            result.andExpect(status().isNotFound());
        }
        as(outsider, get("/api/v1/weddings")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("não alcança a família de um casamento usando o id de outro")
    void cannotMixWeddingIds() throws Exception {
        Session victim = newSession();
        String victimFamily = read(createFamily(victim, createWedding(victim)), "$.id");
        Session attacker = newSession();
        String ownWedding = createWedding(attacker);

        as(attacker, delete("/api/v1/weddings/" + ownWedding + "/families/" + victimFamily)).andExpect(status().isNotFound());
        as(attacker, post("/api/v1/weddings/" + ownWedding + "/families/" + victimFamily + "/invite/regenerate"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("organizador cuida dos convidados, mas não administra o casamento")
    void organizerHasLimitedPowers() throws Exception {
        Session bride = newSession();
        Session organizer = newSession();
        String weddingId = createWedding(bride);
        joinTeam(bride, weddingId, organizer, "ORGANIZER");

        createFamily(organizer, weddingId);

        as(organizer, delete("/api/v1/weddings/" + weddingId)).andExpect(status().isForbidden());
        as(organizer, post("/api/v1/weddings/" + weddingId + "/team/invitations"), """
                {"email": "amigo@exemplo.com", "role": "BRIDE"}""").andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("convite de equipe só vale para o e-mail convidado")
    void teamInvitationIsPersonal() throws Exception {
        Session bride = newSession();
        Session invited = newSession();
        Session thief = newSession();
        String weddingId = createWedding(bride);
        as(bride, post("/api/v1/weddings/" + weddingId + "/team/invitations"), """
                {"email": "%s", "role": "GROOM"}""".formatted(invited.email())).andExpect(status().isAccepted());
        String body = "{\"token\": \"" + sentEmails.lastTokenTo(invited.email()) + "\"}";

        as(thief, post("/api/v1/team-invitations/accept"), body).andExpect(status().isForbidden());
        as(invited, post("/api/v1/team-invitations/accept"), body).andExpect(status().isOk());
        as(invited, post("/api/v1/team-invitations/accept"), body).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("valida campos e recusa propriedades desconhecidas")
    void validatesInput() throws Exception {
        Session session = newSession();
        as(session, post("/api/v1/weddings"), """
                {"title": " ", "eventDate": "2000-01-01", "eventTime": "10:00", "venue": "X", "rsvpDeadline": "2000-01-01", "role": "BRIDE"}
                """).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.eventDate").exists());

        as(session, put("/api/v1/me"), """
                {"name": "Ana", "phone": null, "active": false}""").andExpect(status().isBadRequest());
    }
}
