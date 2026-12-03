package pl.dchmiela.corporatecredit.creditapplication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import pl.dchmiela.corporatecredit.PostgresContainerConfiguration;

@SpringBootTest(properties = "credit.vat-registry.enabled=false")
@AutoConfigureMockMvc
@Import(PostgresContainerConfiguration.class)
class CreditDecisionPersistenceTest {

    private static final String ANALYST = "analyst";
    private static final String APPROVER = "approver";
    private static final String ANALYST_ROLE = "ANALYST";
    private static final String APPROVER_ROLE = "APPROVER";
    private static final String BASE_PATH = "/api/v1/credit-applications";
    private static final String DECISION_SUFFIX = "/decision";
    private static final String CREATE_BODY = """
            {"companyName":"Acme","taxId":"1234567890","amount":250000.50,"currency":"EUR","termMonths":36}""";
    private static final String REJECT_BODY = """
            {"decision":"REJECT","reason":"Insufficient collateral"}""";
    private static final String APPROVE_BODY = """
            {"decision":"APPROVE"}""";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void decisionIsStoredAndReturnedByGet() throws Exception {
        String location = createApplication();

        MvcResult decision = postDecision(location, REJECT_BODY, APPROVER);
        MvcResult fetched = mockMvc.perform(get(location).with(user(ANALYST).roles(ANALYST_ROLE))).andReturn();

        assertThat(decision.getResponse().getStatus()).isEqualTo(200);
        assertThat(fetched.getResponse().getContentAsString())
                .contains("\"status\":\"REJECTED\"")
                .contains("\"decisionReason\":\"Insufficient collateral\"")
                .isEqualTo(decision.getResponse().getContentAsString());
    }

    @Test
    void secondDecisionReturns409() throws Exception {
        String location = createApplication();
        postDecision(location, APPROVE_BODY, APPROVER);

        MvcResult second = postDecision(location, REJECT_BODY, APPROVER);

        assertThat(second.getResponse().getStatus()).isEqualTo(409);
    }

    @Test
    void decisionByTheSubmitterIsForbiddenAndLeavesApplicationSubmitted() throws Exception {
        String location = createApplication();

        MvcResult decision = postDecision(location, APPROVE_BODY, ANALYST);
        MvcResult fetched = mockMvc.perform(get(location).with(user(ANALYST).roles(ANALYST_ROLE))).andReturn();

        assertThat(decision.getResponse().getStatus()).isEqualTo(403);
        assertThat(fetched.getResponse().getContentAsString()).contains("\"status\":\"SUBMITTED\"");
    }

    @Test
    void submitterLoginIsStoredInCreatedByColumn() throws Exception {
        String location = createApplication();
        String id = location.substring(location.lastIndexOf('/') + 1);

        String createdBy = jdbcTemplate.queryForObject(
                "select created_by from credit_application where id = ?", String.class, UUID.fromString(id));

        assertThat(createdBy).isEqualTo(ANALYST);
    }

    private String createApplication() throws Exception {
        MvcResult created = mockMvc.perform(post(BASE_PATH).with(user(ANALYST).roles(ANALYST_ROLE))
                        .contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andReturn();
        return created.getResponse().getHeader(HttpHeaders.LOCATION);
    }

    private MvcResult postDecision(String location, String body, String login) throws Exception {
        return mockMvc.perform(post(location + DECISION_SUFFIX).with(user(login).roles(APPROVER_ROLE))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn();
    }
}
