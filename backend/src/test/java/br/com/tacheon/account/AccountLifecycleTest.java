package br.com.tacheon.account;

import br.com.tacheon.support.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountLifecycleTest extends IntegrationTest {

    private void deleteAccount(Session session) throws Exception {
        as(session, post("/api/v1/me/deletion"), "{\"password\": \"" + PASSWORD + "\"}").andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("excluir a conta apaga casamentos sem mais ninguém e transfere os demais")
    void deletionReleasesWeddings() throws Exception {
        Session owner = newSession();
        Session organizer = newSession();
        Session groom = newSession();
        String lonely = createWedding(owner);
        String shared = createWedding(owner);
        joinTeam(owner, shared, organizer, "ORGANIZER");
        joinTeam(owner, shared, groom, "GROOM");

        deleteAccount(owner);

        as(owner, get("/api/v1/me")).andExpect(status().isUnauthorized());
        as(groom, get("/api/v1/weddings/" + shared)).andExpect(jsonPath("$.owner").value(true));
        as(organizer, get("/api/v1/weddings/" + shared)).andExpect(jsonPath("$.owner").value(false));
        long remaining = jdbc.sql("SELECT count(*) FROM weddings WHERE id = CAST(? AS uuid)").param(lonely)
                .query(Long.class).single();
        assertThat(remaining).isZero();
    }

    @Test
    @DisplayName("excluir a conta exige a senha")
    void deletionRequiresPassword() throws Exception {
        as(newSession(), post("/api/v1/me/deletion"), "{\"password\": \"errada\"}")
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    @DisplayName("exporta os dados pessoais")
    void exportsPersonalData() throws Exception {
        Session session = newSession();
        createWedding(session);

        as(session, get("/api/v1/me/export")).andExpect(status().isOk())
                .andExpect(jsonPath("$.profile.email").value(session.email()))
                .andExpect(jsonPath("$.weddings[0]").value("Ana e Bruno"));
    }

    @Test
    @DisplayName("a aplicação não consegue alterar a auditoria nem o schema")
    void databaseUserHasLeastPrivilege() {
        assertThatThrownBy(() -> jdbc.sql("DELETE FROM audit_events").update()).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.sql("UPDATE audit_events SET type = 'X'").update())
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.sql("DROP TABLE users").update()).isInstanceOf(DataAccessException.class);
    }
}
