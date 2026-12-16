package br.com.tacheon.invite;

import br.com.tacheon.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class InviteFlowTest extends IntegrationTest {

    private Session bride;
    private String weddingId;
    private String familyPath;
    private String token;
    private String carla;
    private String leo;

    @BeforeEach
    void createInvite() throws Exception {
        bride = newSession();
        weddingId = createWedding(bride);
        MvcResult family = createFamily(bride, weddingId);
        familyPath = "/api/v1/weddings/" + weddingId + "/families/" + read(family, "$.id");
        token = tokenOf(read(family, "$.invite.link"));
        carla = read(family, "$.guests[0].id");
        leo = read(family, "$.guests[1].id");
    }

    private ResultActions view(String inviteToken) throws Exception {
        return mvc.perform(get("/api/v1/public/invite").header("X-Invite-Token", inviteToken));
    }

    private ResultActions answer(String firstGuest, String secondGuest) throws Exception {
        return mvc.perform(put("/api/v1/public/invite/rsvp").header("X-Invite-Token", token)
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"answers": [{"guestId": "%s", "attending": true, "dietaryNotes": "Alergia a camarão"},
                                     {"guestId": "%s", "attending": false, "dietaryNotes": "ignorar"}],
                         "message": "Estaremos lá!"}""".formatted(firstGuest, secondGuest)));
    }

    @Test
    @DisplayName("convidado responde sem conta e a equipe é avisada")
    void guestAnswersInvite() throws Exception {
        view(token).andExpect(status().isOk())
                .andExpect(jsonPath("$.familyName").value("Família Souza"))
                .andExpect(jsonPath("$.contactPhone").doesNotExist());

        answer(carla, leo).andExpect(status().isOk());

        as(bride, get("/api/v1/weddings/" + weddingId + "/summary"))
                .andExpect(jsonPath("$.confirmed").value(1))
                .andExpect(jsonPath("$.rejected").value(1))
                .andExpect(jsonPath("$.confirmedAdults").value(1));
        as(bride, get("/api/v1/notifications/unread-count")).andExpect(jsonPath("$.unread").value(1));
        as(bride, get("/api/v1/weddings/" + weddingId + "/families").param("status", "CONFIRMED").param("search", "CARLA"))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].invite.status").value("ANSWERED"))
                .andExpect(jsonPath("$.items[0].guests[1].dietaryNotes").isEmpty());
    }

    @Test
    @DisplayName("não aceita convidado de outra família nem resposta incompleta ou repetida")
    void rejectsForeignGuests() throws Exception {
        String stranger = read(createFamily(bride, weddingId), "$.guests[0].id");

        answer(carla, stranger).andExpect(status().isUnprocessableContent());
        answer(carla, carla).andExpect(status().isUnprocessableContent());
    }

    @Test
    @DisplayName("gerar novo link ou cancelar invalida o link anterior")
    void oldLinksStopWorking() throws Exception {
        MvcResult regenerated = as(bride, post(familyPath + "/invite/regenerate")).andExpect(status().isOk()).andReturn();
        String newToken = tokenOf(read(regenerated, "$.link"));

        view(token).andExpect(status().isNotFound());
        view(newToken).andExpect(status().isOk());

        as(bride, post(familyPath + "/invite/cancel")).andExpect(status().isOk());
        view(newToken).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("depois do prazo o convite abre, mas não aceita resposta")
    void closesAfterDeadline() throws Exception {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        as(bride, put("/api/v1/weddings/" + weddingId), """
                {"title": "Ana e Bruno", "eventDate": "%s", "eventTime": "16:30", "venue": "Sítio", "rsvpDeadline": "%s"}
                """.formatted(yesterday.plusDays(10), yesterday)).andExpect(status().isOk());

        view(token).andExpect(status().isOk()).andExpect(jsonPath("$.rsvpOpen").value(false));
        answer(carla, leo).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("contatos, restrições e token ficam protegidos no banco")
    void personalDataIsProtectedAtRest() throws Exception {
        answer(carla, leo).andExpect(status().isOk());

        String stored = jdbc.sql("""
                SELECT concat_ws('|', f.contact_email, f.contact_phone, g.dietary_notes, i.token_hash)
                FROM families f JOIN guests g ON g.family_id = f.id JOIN invites i ON i.family_id = f.id
                WHERE g.id = CAST(? AS uuid)""").param(carla).query(String.class).single();

        assertThat(stored).contains("v1:").doesNotContain("souza@exemplo.com", "912345678", "camarão", token);
    }

    @Test
    @DisplayName("editar a família preserva as respostas de quem continua na lista")
    void editingKeepsAnswers() throws Exception {
        answer(carla, leo).andExpect(status().isOk());

        as(bride, put(familyPath), """
                {"name": "Souza e amigos", "guests": [{"name": "Nova Pessoa", "ageGroup": "ADULT"},
                 {"id": "%s", "name": "Carla S.", "ageGroup": "ADULT"}]}""".formatted(carla))
                .andExpect(status().isOk());

        as(bride, get("/api/v1/weddings/" + weddingId + "/families"))
                .andExpect(jsonPath("$.items[0].guests.length()").value(2))
                .andExpect(jsonPath("$.items[0].guests[0].rsvpStatus").value("PENDING"))
                .andExpect(jsonPath("$.items[0].guests[1].name").value("Carla S."))
                .andExpect(jsonPath("$.items[0].guests[1].rsvpStatus").value("CONFIRMED"));
        as(bride, delete(familyPath)).andExpect(status().isNoContent());
        view(token).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("envia o convite por e-mail com o link correto")
    void sendsInviteByEmail() throws Exception {
        as(bride, post(familyPath + "/invite/send-email")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SENT"));

        assertThat(sentEmails.lastTokenTo("souza@exemplo.com")).isEqualTo(token);
    }

    @Test
    @DisplayName("CSV neutraliza fórmulas")
    void csvNeutralizesFormulas() throws Exception {
        as(bride, post("/api/v1/weddings/" + weddingId + "/families"), """
                {"name": "=HYPERLINK(1)", "guests": [{"name": "Ana; \\"B\\"", "ageGroup": "ADULT"}]}""")
                .andExpect(status().isCreated());

        String csv = as(bride, get("/api/v1/weddings/" + weddingId + "/guests.csv")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(csv).contains("\"'=HYPERLINK(1)\"", "\"Ana; \"\"B\"\"\"", "\"Carla Souza\"");
    }
}
