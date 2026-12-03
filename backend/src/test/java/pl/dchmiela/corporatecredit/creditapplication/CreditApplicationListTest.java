package pl.dchmiela.corporatecredit.creditapplication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import pl.dchmiela.corporatecredit.security.CreditSecurityProperties;
import pl.dchmiela.corporatecredit.security.SecurityConfiguration;
import pl.dchmiela.corporatecredit.config.ClockConfig;
import pl.dchmiela.corporatecredit.vatregistry.VatRegistryVerifier;

@WebMvcTest(CreditApplicationController.class)
@Import({CreditApplicationService.class, ClockConfig.class, SecurityConfiguration.class})
@EnableConfigurationProperties({CreditApplicationProperties.class, CreditSecurityProperties.class})
@WithMockUser(username = "analyst", roles = {"ANALYST", "APPROVER"})
class CreditApplicationListTest {

    private static final String CREATED_BY = "analyst";
    private static final String BASE_PATH = "/api/v1/credit-applications";
    private static final UUID APPLICATION_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:00:00Z");
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;
    private static final long TOTAL_ELEMENTS = 45;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreditApplicationRepository repository;

    @MockitoBean
    private VatRegistryVerifier vatRegistryVerifier;

    @BeforeEach
    void stubRepository() {
        when(repository.search(any(CreditApplicationQuery.class)))
                .thenAnswer(call -> {
                    CreditApplicationQuery query = call.getArgument(0);
                    return new PageResult<>(List.of(application()), query.page(), query.size(), TOTAL_ELEMENTS);
                });
    }

    @Test
    void defaultParametersUsePageZeroConfiguredSizeAndNewestFirst() throws Exception {
        mockMvc.perform(get(BASE_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(APPLICATION_ID.toString()))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(DEFAULT_SIZE))
                .andExpect(jsonPath("$.totalElements").value(TOTAL_ELEMENTS))
                .andExpect(jsonPath("$.totalPages").value(3));

        assertThat(capturedQuery()).isEqualTo(new CreditApplicationQuery(
                null, 0, DEFAULT_SIZE, new ApplicationSort(SortField.CREATED_AT, SortDirection.DESC)));
    }

    @Test
    void statusFilterAndExplicitParametersAreForwarded() throws Exception {
        mockMvc.perform(get(BASE_PATH).param("status", "SUBMITTED").param("page", "1")
                        .param("size", "10").param("sort", "amount,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalPages").value(5));

        assertThat(capturedQuery()).isEqualTo(new CreditApplicationQuery(
                ApplicationStatus.SUBMITTED, 1, 10, new ApplicationSort(SortField.AMOUNT, SortDirection.ASC)));
    }

    @Test
    void sizeAboveMaximumReturns400WithSizeError() throws Exception {
        mockMvc.perform(get(BASE_PATH).param("size", String.valueOf(MAX_SIZE + 1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("size"));

        verify(repository, never()).search(any(CreditApplicationQuery.class));
    }

    @Test
    void unknownSortFieldReturns400WithSortError() throws Exception {
        mockMvc.perform(get(BASE_PATH).param("sort", "companyName,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("sort"));
    }

    @Test
    void negativePageReturns400WithPageError() throws Exception {
        mockMvc.perform(get(BASE_PATH).param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("page"));
    }

    @Test
    void unknownStatusReturns400() throws Exception {
        mockMvc.perform(get(BASE_PATH).param("status", "PENDING"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    private CreditApplicationQuery capturedQuery() {
        ArgumentCaptor<CreditApplicationQuery> captor = ArgumentCaptor.forClass(CreditApplicationQuery.class);
        verify(repository).search(captor.capture());
        return captor.getValue();
    }

    private CreditApplication application() {
        return new CreditApplication(
                APPLICATION_ID, "Acme", "1234567890", new BigDecimal("250000"),
                CreditCurrency.PLN, 36, ApplicationStatus.SUBMITTED, CREATED_AT, CREATED_BY, null, null, 0);
    }
}
