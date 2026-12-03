package pl.dchmiela.corporatecredit.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.dchmiela.corporatecredit.creditapplication.ApplicationStatus;
import pl.dchmiela.corporatecredit.creditapplication.CreditApplication;
import pl.dchmiela.corporatecredit.creditapplication.CreditApplicationController;
import pl.dchmiela.corporatecredit.creditapplication.CreditApplicationRequest;
import pl.dchmiela.corporatecredit.creditapplication.CreditApplicationService;
import pl.dchmiela.corporatecredit.creditapplication.CreditCurrency;
import pl.dchmiela.corporatecredit.creditapplication.DecisionRequest;
import pl.dchmiela.corporatecredit.creditapplication.PageResult;

@WebMvcTest(CreditApplicationController.class)
@Import(SecurityConfiguration.class)
@EnableConfigurationProperties(CreditSecurityProperties.class)
class SecurityAuthorizationTest {

    private static final String BASE_PATH = "/api/v1/credit-applications";
    private static final UUID APPLICATION_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final String DECISION_PATH = BASE_PATH + "/" + APPLICATION_ID + "/decision";
    private static final String ANALYST = "ANALYST";
    private static final String APPROVER = "APPROVER";
    private static final String CREATE_BODY = """
            {"companyName":"Acme","taxId":"1234567890","amount":250000,"currency":"PLN","termMonths":36}""";
    private static final String DECISION_BODY = """
            {"decision":"APPROVE"}""";
    private static final String DEMO_ANALYST = "analyst";
    private static final String DEMO_ANALYST_PASSWORD = "analyst123";
    private static final String WRONG_PASSWORD = "wrong";
    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreditApplicationService service;

    @BeforeEach
    void stubService() {
        CreditApplication application = new CreditApplication(
                APPLICATION_ID, "Acme", "1234567890", new BigDecimal("250000"), CreditCurrency.PLN, 36,
                ApplicationStatus.SUBMITTED, CREATED_AT, "analyst", null, null, 0);
        when(service.create(any(CreditApplicationRequest.class), anyString())).thenReturn(application);
        when(service.decide(any(UUID.class), any(DecisionRequest.class), anyString())).thenReturn(application);
        when(service.get(APPLICATION_ID)).thenReturn(application);
        when(service.list(any())).thenReturn(new PageResult<>(List.of(application), 0, 20, 1));
    }

    @Test
    void listWithoutLoginReturns401ProblemDetail() throws Exception {
        mockMvc.perform(get(BASE_PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Basic realm=\"corporate-credit\""))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("Authentication is required"));
    }

    @Test
    void ajaxRequestWithoutLoginGets401WithoutBasicChallenge() throws Exception {
        mockMvc.perform(get(BASE_PATH).header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void ajaxRequestWithWrongPasswordGets401WithoutBasicChallenge() throws Exception {
        mockMvc.perform(get(BASE_PATH).header("X-Requested-With", "XMLHttpRequest")
                        .with(httpBasic(DEMO_ANALYST, WRONG_PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"));
    }

    @Test
    void createWithoutLoginReturns401() throws Exception {
        mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        mockMvc.perform(get(BASE_PATH).with(httpBasic(DEMO_ANALYST, WRONG_PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void configuredDemoUserCanLogInWithBasic() throws Exception {
        mockMvc.perform(get(BASE_PATH).with(httpBasic(DEMO_ANALYST, DEMO_ANALYST_PASSWORD)))
                .andExpect(status().isOk());
    }

    @Test
    void analystCannotDecideAndGets403ProblemDetail() throws Exception {
        mockMvc.perform(post(DECISION_PATH).with(user("analyst").roles(ANALYST))
                        .contentType(MediaType.APPLICATION_JSON).content(DECISION_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void approverCannotCreateAndGets403() throws Exception {
        mockMvc.perform(post(BASE_PATH).with(user("approver").roles(APPROVER))
                        .contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void analystCanCreate() throws Exception {
        mockMvc.perform(post(BASE_PATH).with(user("analyst").roles(ANALYST))
                        .contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andExpect(status().isCreated());
    }

    @Test
    void approverCanDecide() throws Exception {
        mockMvc.perform(post(DECISION_PATH).with(user("approver").roles(APPROVER))
                        .contentType(MediaType.APPLICATION_JSON).content(DECISION_BODY))
                .andExpect(status().isOk());
    }

    @Test
    void bothRolesCanRead() throws Exception {
        mockMvc.perform(get(BASE_PATH).with(user("analyst").roles(ANALYST))).andExpect(status().isOk());
        mockMvc.perform(get(BASE_PATH + "/" + APPLICATION_ID).with(user("approver").roles(APPROVER)))
                .andExpect(status().isOk());
    }

    @Test
    void userWithoutKnownRoleCannotRead() throws Exception {
        mockMvc.perform(get(BASE_PATH).with(user("guest").roles("GUEST")))
                .andExpect(status().isForbidden());
    }
}
