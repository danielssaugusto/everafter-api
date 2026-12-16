package br.com.tacheon.support;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Sobe a aplicação inteira contra um PostgreSQL real e oferece atalhos para os cenários. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTest {

    protected static final String PASSWORD = "girassol-azul-42";

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected SentEmails sentEmails;
    @Autowired
    protected JdbcClient jdbc;
    @MockitoBean
    protected JavaMailSender mailSender;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", TestDatabase::jdbcUrl);
        registry.add("DB_APP_USER", () -> TestDatabase.APP);
        registry.add("DB_APP_PASSWORD", () -> TestDatabase.PASSWORD);
        registry.add("DB_OWNER_USER", () -> TestDatabase.OWNER);
        registry.add("DB_OWNER_PASSWORD", () -> TestDatabase.PASSWORD);
    }

    public record Session(String email, String accessToken, Cookie refreshCookie) {
    }

    protected static String newEmail() {
        return "pessoa-" + UUID.randomUUID() + "@exemplo.com";
    }

    protected ResultActions postJson(String path, String json) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected ResultActions as(Session session, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + session.accessToken()));
    }

    protected ResultActions as(Session session, MockHttpServletRequestBuilder request, String json) throws Exception {
        return as(session, request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected void register(String email) throws Exception {
        postJson("/api/v1/auth/register", """
                {"name": "Pessoa Teste", "email": "%s", "phone": null, "password": "%s"}
                """.formatted(email, PASSWORD)).andExpect(status().isAccepted());
    }

    protected ResultActions login(String email, String password) throws Exception {
        return postJson("/api/v1/auth/login", """
                {"email": "%s", "password": "%s"}""".formatted(email, password));
    }

    protected Session newSession() throws Exception {
        String email = newEmail();
        register(email);
        postJson("/api/v1/auth/verify-email", """
                {"token": "%s"}""".formatted(sentEmails.lastTokenTo(email))).andExpect(status().isNoContent());
        return loginAs(email);
    }

    protected Session loginAs(String email) throws Exception {
        MvcResult result = login(email, PASSWORD).andExpect(status().isOk()).andReturn();
        return new Session(email, read(result, "$.accessToken"), result.getResponse().getCookie("everafter_refresh"));
    }

    protected static <T> T read(MvcResult result, String path) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8), path);
    }

    protected String createWedding(Session session) throws Exception {
        return createWedding(session, "BRIDE");
    }

    protected String createWedding(Session session, String role) throws Exception {
        LocalDate date = LocalDate.now().plusMonths(6);
        return read(as(session, post("/api/v1/weddings"), """
                {"title": "Ana e Bruno", "eventDate": "%s", "eventTime": "16:30", "venue": "Sítio das Flores",
                 "address": "Rua A, 10", "welcomeText": "Que bom ter você aqui", "rsvpDeadline": "%s", "role": "%s"}
                """.formatted(date, date.minusDays(30), role)).andExpect(status().isCreated()).andReturn(), "$.id");
    }

    protected MvcResult createFamily(Session session, String weddingId) throws Exception {
        return as(session, post("/api/v1/weddings/" + weddingId + "/families"), """
                {"name": "Família Souza", "contactEmail": "souza@exemplo.com", "contactPhone": "+5511912345678",
                 "guests": [{"name": "Carla Souza", "ageGroup": "ADULT"}, {"name": "Léo Souza", "ageGroup": "CHILD"}]}
                """).andExpect(status().isCreated()).andReturn();
    }

    protected static String tokenOf(String link) {
        return link.substring(link.indexOf('#') + 1);
    }

    protected void joinTeam(Session admin, String weddingId, Session newcomer, String role) throws Exception {
        as(admin, post("/api/v1/weddings/" + weddingId + "/team/invitations"), """
                {"email": "%s", "role": "%s"}""".formatted(newcomer.email(), role)).andExpect(status().isAccepted());
        as(newcomer, post("/api/v1/team-invitations/accept"), """
                {"token": "%s"}""".formatted(sentEmails.lastTokenTo(newcomer.email()))).andExpect(status().isOk());
    }
}
