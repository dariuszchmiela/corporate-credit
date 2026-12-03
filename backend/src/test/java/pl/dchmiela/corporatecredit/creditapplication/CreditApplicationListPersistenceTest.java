package pl.dchmiela.corporatecredit.creditapplication;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import pl.dchmiela.corporatecredit.PostgresContainerConfiguration;

@SpringBootTest(properties = "credit.vat-registry.enabled=false")
@AutoConfigureMockMvc
@Import(PostgresContainerConfiguration.class)
class CreditApplicationListPersistenceTest {

    private static final String LOGIN = "analyst";
    private static final String ROLE = "ANALYST";
    private static final String CREATED_BY = "analyst";
    private static final String BASE_PATH = "/api/v1/credit-applications";
    private static final int TOTAL = 25;
    private static final int APPROVED_COUNT = 10;
    private static final int DEFAULT_SIZE = 20;
    private static final Instant FIRST_CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");
    private static final BigDecimal BASE_AMOUNT = new BigDecimal("10000");
    private static final BigDecimal AMOUNT_STEP = new BigDecimal("1000");
    private static final int AMOUNT_SCRAMBLE = 7;
    private static final BigDecimal LOWEST_AMOUNT = new BigDecimal("10000.00");
    private static final BigDecimal HIGHEST_AMOUNT = new BigDecimal("34000.00");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CreditApplicationRepository repository;

    @Autowired
    private CreditApplicationJpaRepository jpaRepository;

    @BeforeEach
    void insertApplications() {
        jpaRepository.deleteAll();
        IntStream.range(0, TOTAL).forEach(index -> repository.save(application(index)));
    }

    @Test
    void firstPageHoldsDefaultSizeAndReportsTotals() throws Exception {
        mockMvc.perform(get(BASE_PATH).with(user(LOGIN).roles(ROLE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(DEFAULT_SIZE))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(DEFAULT_SIZE))
                .andExpect(jsonPath("$.totalElements").value(TOTAL))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void secondPageHoldsTheRemainingApplications() throws Exception {
        mockMvc.perform(get(BASE_PATH).with(user(LOGIN).roles(ROLE)).param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(TOTAL - DEFAULT_SIZE))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalElements").value(TOTAL));
    }

    @Test
    void defaultSortIsNewestFirst() throws Exception {
        mockMvc.perform(get(BASE_PATH).with(user(LOGIN).roles(ROLE)))
                .andExpect(jsonPath("$.content[0].createdAt")
                        .value(FIRST_CREATED_AT.plusSeconds(TOTAL - 1).toString()));
    }

    @Test
    void statusFilterCountsOnlyMatchingApplications() throws Exception {
        mockMvc.perform(get(BASE_PATH).with(user(LOGIN).roles(ROLE)).param("status", "APPROVED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(APPROVED_COUNT))
                .andExpect(jsonPath("$.totalElements").value(APPROVED_COUNT))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.content[0].status").value("APPROVED"));

        mockMvc.perform(get(BASE_PATH).with(user(LOGIN).roles(ROLE)).param("status", "SUBMITTED"))
                .andExpect(jsonPath("$.totalElements").value(TOTAL - APPROVED_COUNT));
    }

    @Test
    void sortByAmountAscendingStartsWithTheLowestAmount() throws Exception {
        mockMvc.perform(get(BASE_PATH).with(user(LOGIN).roles(ROLE)).param("sort", "amount,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].amount").value(LOWEST_AMOUNT.doubleValue()))
                .andExpect(jsonPath("$.content[1].amount").value(11000.0))
                .andExpect(jsonPath("$.totalElements").value(TOTAL));
    }

    @Test
    void sortByAmountDescendingStartsWithTheHighestAmount() throws Exception {
        mockMvc.perform(get(BASE_PATH).with(user(LOGIN).roles(ROLE)).param("sort", "amount,desc"))
                .andExpect(jsonPath("$.content[0].amount").value(HIGHEST_AMOUNT.doubleValue()));
    }

    @Test
    void sizeAboveMaximumReturns400() throws Exception {
        mockMvc.perform(get(BASE_PATH).with(user(LOGIN).roles(ROLE)).param("size", "101"))
                .andExpect(status().isBadRequest());
    }

    private CreditApplication application(int index) {
        ApplicationStatus applicationStatus = index < APPROVED_COUNT
                ? ApplicationStatus.APPROVED
                : ApplicationStatus.SUBMITTED;
        BigDecimal amount = BASE_AMOUNT.add(AMOUNT_STEP.multiply(BigDecimal.valueOf((long) index * AMOUNT_SCRAMBLE % TOTAL)))
                .setScale(2);
        return new CreditApplication(
                UUID.randomUUID(), "Company " + index, "1234567890", amount, CreditCurrency.PLN, 12,
                applicationStatus, FIRST_CREATED_AT.plusSeconds(index), CREATED_BY, null, null, 0);
    }
}
