package pl.dchmiela.corporatecredit.creditapplication;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import pl.dchmiela.corporatecredit.security.CreditSecurityProperties;
import pl.dchmiela.corporatecredit.security.SecurityConfiguration;

@WebMvcTest(CreditApplicationController.class)
@Import(SecurityConfiguration.class)
@EnableConfigurationProperties(CreditSecurityProperties.class)
@WithMockUser(username = "analyst", roles = {"ANALYST", "APPROVER"})
class CreditApplicationControllerTest {

    private static final String USER = "analyst";
    private static final String BASE_PATH = "/api/v1/credit-applications";
    private static final UUID APPLICATION_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:00:00Z");
    private static final String VALID_BODY = """
            {"companyName":"Acme","taxId":"1234567890","amount":250000,"currency":"PLN","termMonths":36}""";
    private static final String INVALID_FIELDS_BODY = """
            {"companyName":"  ","taxId":"123","currency":"PLN","termMonths":36}""";
    private static final String UNKNOWN_CURRENCY_BODY = """
            {"companyName":"Acme","taxId":"1234567890","amount":250000,"currency":"USD","termMonths":36}""";
    private static final String THREE_DECIMALS_BODY = """
            {"companyName":"Acme","taxId":"1234567890","amount":250000.123,"currency":"PLN","termMonths":36}""";
    private static final String DECISION_PATH = BASE_PATH + "/" + APPLICATION_ID + "/decision";
    private static final Instant DECIDED_AT = Instant.parse("2026-01-16T09:30:00Z");
    private static final String APPROVE_BODY = """
            {"decision":"APPROVE"}""";
    private static final String REJECT_WITH_REASON_BODY = """
            {"decision":"REJECT","reason":"Insufficient collateral"}""";
    private static final String REJECT_WITHOUT_REASON_BODY = """
            {"decision":"REJECT"}""";
    private static final String LIMIT_MESSAGE = "must be between 10000 and 5000000";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreditApplicationService service;

    @Test
    void createReturns201WithLocationAndBody() throws Exception {
        when(service.create(any(CreditApplicationRequest.class), eq(USER))).thenReturn(storedApplication());

        mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost" + BASE_PATH + "/" + APPLICATION_ID))
                .andExpect(jsonPath("$.id").value(APPLICATION_ID.toString()))
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.companyName").value("Acme"))
                .andExpect(jsonPath("$.createdAt").value(CREATED_AT.toString()));
    }

    @Test
    void createReturns400ProblemDetailWithFieldErrors() throws Exception {
        mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content(INVALID_FIELDS_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.length()").value(3))
                .andExpect(jsonPath("$.errors[?(@.field=='companyName')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field=='taxId')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field=='amount')]").exists());
    }

    @Test
    void createReturns400ForAmountWithThreeDecimalPlaces() throws Exception {
        mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content(THREE_DECIMALS_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("amount"));
    }

    @Test
    void createReturns400ForUnknownCurrency() throws Exception {
        mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content(UNKNOWN_CURRENCY_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void createReturns400WhenAmountIsOutsideLimits() throws Exception {
        when(service.create(any(CreditApplicationRequest.class), eq(USER)))
                .thenThrow(new CreditApplicationLimitException(
                        List.of(new FieldViolation("amount", LIMIT_MESSAGE))));

        mockMvc.perform(post(BASE_PATH).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("amount"))
                .andExpect(jsonPath("$.errors[0].message").value(LIMIT_MESSAGE));
    }

    @Test
    void getReturns200WithApplication() throws Exception {
        when(service.get(APPLICATION_ID)).thenReturn(storedApplication());

        mockMvc.perform(get(BASE_PATH + "/" + APPLICATION_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(APPLICATION_ID.toString()));
    }

    @Test
    void getReturns404ProblemDetailForUnknownId() throws Exception {
        when(service.get(APPLICATION_ID)).thenThrow(new CreditApplicationNotFoundException(APPLICATION_ID));

        mockMvc.perform(get(BASE_PATH + "/" + APPLICATION_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void decideReturns200ForApproval() throws Exception {
        when(service.decide(eq(APPLICATION_ID), any(DecisionRequest.class), eq(USER)))
                .thenReturn(decidedApplication(ApplicationStatus.APPROVED, null));

        mockMvc.perform(post(DECISION_PATH).contentType(MediaType.APPLICATION_JSON).content(APPROVE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.decidedAt").value(DECIDED_AT.toString()));
    }

    @Test
    void decideReturns200ForRejectionWithReason() throws Exception {
        when(service.decide(eq(APPLICATION_ID), any(DecisionRequest.class), eq(USER)))
                .thenReturn(decidedApplication(ApplicationStatus.REJECTED, "Insufficient collateral"));

        mockMvc.perform(post(DECISION_PATH).contentType(MediaType.APPLICATION_JSON).content(REJECT_WITH_REASON_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.decisionReason").value("Insufficient collateral"));
    }

    @Test
    void decideReturns400WithReasonFieldWhenRejectingWithoutReason() throws Exception {
        mockMvc.perform(post(DECISION_PATH).contentType(MediaType.APPLICATION_JSON).content(REJECT_WITHOUT_REASON_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("reason"));
    }

    @Test
    void decideReturns404ForUnknownApplication() throws Exception {
        when(service.decide(eq(APPLICATION_ID), any(DecisionRequest.class), eq(USER)))
                .thenThrow(new CreditApplicationNotFoundException(APPLICATION_ID));

        mockMvc.perform(post(DECISION_PATH).contentType(MediaType.APPLICATION_JSON).content(APPROVE_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void decideReturns409WhenStatusDoesNotAllowTransition() throws Exception {
        when(service.decide(eq(APPLICATION_ID), any(DecisionRequest.class), eq(USER)))
                .thenThrow(new InvalidStatusTransitionException(ApplicationStatus.APPROVED, ApplicationStatus.REJECTED));

        mockMvc.perform(post(DECISION_PATH).contentType(MediaType.APPLICATION_JSON).content(APPROVE_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void decideReturns409OnOptimisticLockFailure() throws Exception {
        when(service.decide(eq(APPLICATION_ID), any(DecisionRequest.class), eq(USER)))
                .thenThrow(new OptimisticLockingFailureException("stale version"));

        mockMvc.perform(post(DECISION_PATH).contentType(MediaType.APPLICATION_JSON).content(APPROVE_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void decideReturns403WhenDecisionMakerSubmittedTheApplication() throws Exception {
        when(service.decide(eq(APPLICATION_ID), any(DecisionRequest.class), eq(USER)))
                .thenThrow(new FourEyesViolationException());

        mockMvc.perform(post(DECISION_PATH).contentType(MediaType.APPLICATION_JSON).content(APPROVE_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").value(FourEyesViolationException.MESSAGE));
    }

    private CreditApplication decidedApplication(ApplicationStatus status, String reason) {
        return new CreditApplication(
                APPLICATION_ID, "Acme", "1234567890", new BigDecimal("250000"),
                CreditCurrency.PLN, 36, status, CREATED_AT, USER, DECIDED_AT, reason, 1);
    }

    private CreditApplication storedApplication() {
        return new CreditApplication(
                APPLICATION_ID, "Acme", "1234567890", new BigDecimal("250000"),
                CreditCurrency.PLN, 36, ApplicationStatus.SUBMITTED, CREATED_AT, USER, null, null, 0);
    }
}
