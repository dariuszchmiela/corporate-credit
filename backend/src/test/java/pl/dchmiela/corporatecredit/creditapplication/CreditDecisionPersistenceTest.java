package pl.dchmiela.corporatecredit.creditapplication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import pl.dchmiela.corporatecredit.PostgresContainerConfiguration;

@SpringBootTest(properties = "credit.vat-registry.enabled=false")
@AutoConfigureMockMvc
@Import(PostgresContainerConfiguration.class)
class CreditDecisionPersistenceTest {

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

    @Test
    void decisionIsStoredAndReturnedByGet() throws Exception {
        String location = createApplication();

        MvcResult decision = postDecision(location, REJECT_BODY);
        MvcResult fetched = mockMvc.perform(get(location)).andReturn();

        assertThat(decision.getResponse().getStatus()).isEqualTo(200);
        assertThat(fetched.getResponse().getContentAsString())
                .contains("\"status\":\"REJECTED\"")
                .contains("\"decisionReason\":\"Insufficient collateral\"")
                .isEqualTo(decision.getResponse().getContentAsString());
    }

    @Test
    void secondDecisionReturns409() throws Exception {
        String location = createApplication();
        postDecision(location, APPROVE_BODY);

        MvcResult second = postDecision(location, REJECT_BODY);

        assertThat(second.getResponse().getStatus()).isEqualTo(409);
    }

    private String createApplication() throws Exception {
        MvcResult created = mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andReturn();
        return created.getResponse().getHeader(HttpHeaders.LOCATION);
    }

    private MvcResult postDecision(String location, String body) throws Exception {
        return mockMvc.perform(post(location + DECISION_SUFFIX).contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn();
    }
}
