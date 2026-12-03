package pl.dchmiela.corporatecredit.creditapplication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.dchmiela.corporatecredit.vatregistry.VatRegistryUnavailableException;
import pl.dchmiela.corporatecredit.vatregistry.VatRegistryVerifier;
import pl.dchmiela.corporatecredit.vatregistry.VatVerificationException;

class CreditApplicationServiceTest {

    private static final String ANALYST = "analyst";
    private static final String APPROVER = "approver";
    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");
    private static final BigDecimal MIN_AMOUNT = new BigDecimal("10000");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("5000000");
    private static final int MIN_TERM = 1;
    private static final int MAX_TERM = 120;
    private static final String COMPANY_NAME = "Acme Sp. z o.o.";
    private static final String TAX_ID = "1234567890";
    private static final BigDecimal VALID_AMOUNT = new BigDecimal("250000");
    private static final int VALID_TERM = 36;
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;
    private static final String REASON = "Insufficient collateral";

    private final StubRepository repository = new StubRepository();
    private final VatRegistryVerifier vatRegistryVerifier = mock(VatRegistryVerifier.class);
    private final CreditApplicationService service = new CreditApplicationService(
            repository,
            new CreditApplicationProperties(MIN_AMOUNT, MAX_AMOUNT, MIN_TERM, MAX_TERM,
                    new CreditApplicationProperties.PageSettings(DEFAULT_PAGE_SIZE, MAX_PAGE_SIZE)),
            Clock.fixed(NOW, ZoneOffset.UTC),
            vatRegistryVerifier);

    @Test
    void createStoresApplicationAsSubmittedWithClockTime() {
        CreditApplication created = service.create(request(VALID_AMOUNT, VALID_TERM), ANALYST);

        assertThat(created.id()).isNotNull();
        assertThat(created.status()).isEqualTo(ApplicationStatus.SUBMITTED);
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.companyName()).isEqualTo(COMPANY_NAME);
        assertThat(created.amount()).isEqualByComparingTo(VALID_AMOUNT);
    }

    @Test
    void getReturnsStoredApplication() {
        CreditApplication created = service.create(request(VALID_AMOUNT, VALID_TERM), ANALYST);

        assertThat(service.get(created.id())).isEqualTo(created);
    }

    @Test
    void getThrowsWhenApplicationIsMissing() {
        UUID unknownId = UUID.randomUUID();

        assertThatThrownBy(() -> service.get(unknownId))
                .isInstanceOf(CreditApplicationNotFoundException.class);
    }

    @Test
    void createAcceptsAmountAndTermOnTheLimits() {
        assertThat(service.create(request(MIN_AMOUNT, MIN_TERM), ANALYST)).isNotNull();
        assertThat(service.create(request(MAX_AMOUNT, MAX_TERM), ANALYST)).isNotNull();
    }

    @Test
    void createRejectsAmountBelowMinimum() {
        assertThatThrownBy(() -> service.create(request(MIN_AMOUNT.subtract(BigDecimal.ONE), VALID_TERM), ANALYST))
                .isInstanceOfSatisfying(CreditApplicationLimitException.class, exception ->
                        assertThat(exception.getViolations())
                                .extracting(FieldViolation::field)
                                .containsExactly(CreditApplicationService.AMOUNT_FIELD));
    }

    @Test
    void createRejectsAmountAboveMaximum() {
        assertThatThrownBy(() -> service.create(request(MAX_AMOUNT.add(BigDecimal.ONE), VALID_TERM), ANALYST))
                .isInstanceOf(CreditApplicationLimitException.class);
    }

    @Test
    void createReportsBothAmountAndTermViolations() {
        assertThatThrownBy(() -> service.create(request(MAX_AMOUNT.add(BigDecimal.ONE), MAX_TERM + 1), ANALYST))
                .isInstanceOfSatisfying(CreditApplicationLimitException.class, exception ->
                        assertThat(exception.getViolations())
                                .extracting(FieldViolation::field)
                                .containsExactly(
                                        CreditApplicationService.AMOUNT_FIELD,
                                        CreditApplicationService.TERM_MONTHS_FIELD));
    }

    @Test
    void decideApprovesApplicationAndStampsClockTime() {
        CreditApplication created = service.create(request(VALID_AMOUNT, VALID_TERM), ANALYST);

        CreditApplication decided = service.decide(created.id(), new DecisionRequest(Decision.APPROVE, null), APPROVER);

        assertThat(decided.status()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(decided.decidedAt()).isEqualTo(NOW);
        assertThat(service.get(created.id())).isEqualTo(decided);
    }

    @Test
    void decideStoresRejectionReason() {
        CreditApplication created = service.create(request(VALID_AMOUNT, VALID_TERM), ANALYST);

        CreditApplication decided = service.decide(created.id(), new DecisionRequest(Decision.REJECT, REASON), APPROVER);

        assertThat(decided.status()).isEqualTo(ApplicationStatus.REJECTED);
        assertThat(decided.decisionReason()).isEqualTo(REASON);
    }

    @Test
    void decideThrowsWhenApplicationIsAlreadyDecided() {
        CreditApplication created = service.create(request(VALID_AMOUNT, VALID_TERM), ANALYST);
        service.decide(created.id(), new DecisionRequest(Decision.APPROVE, null), APPROVER);

        assertThatThrownBy(() -> service.decide(created.id(), new DecisionRequest(Decision.REJECT, REASON), APPROVER))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void decideThrowsWhenApplicationIsMissing() {
        UUID unknownId = UUID.randomUUID();

        assertThatThrownBy(() -> service.decide(unknownId, new DecisionRequest(Decision.APPROVE, null), APPROVER))
                .isInstanceOf(CreditApplicationNotFoundException.class);
    }

    @Test
    void createStoresTheLoginOfTheSubmitter() {
        CreditApplication created = service.create(request(VALID_AMOUNT, VALID_TERM), ANALYST);

        assertThat(created.createdBy()).isEqualTo(ANALYST);
    }

    @Test
    void decideThrowsWhenDecisionMakerSubmittedTheApplication() {
        CreditApplication created = service.create(request(VALID_AMOUNT, VALID_TERM), ANALYST);

        assertThatThrownBy(() -> service.decide(created.id(), new DecisionRequest(Decision.APPROVE, null), ANALYST))
                .isInstanceOf(FourEyesViolationException.class);
        assertThat(service.get(created.id()).status()).isEqualTo(ApplicationStatus.SUBMITTED);
    }

    @Test
    void createVerifiesTaxIdInVatRegistry() {
        service.create(request(VALID_AMOUNT, VALID_TERM), ANALYST);

        verify(vatRegistryVerifier).verify(TAX_ID);
    }

    @Test
    void createDoesNotStoreWhenTaxpayerIsNotActive() {
        doThrow(new VatVerificationException("not active")).when(vatRegistryVerifier).verify(TAX_ID);

        assertThatThrownBy(() -> service.create(request(VALID_AMOUNT, VALID_TERM), ANALYST))
                .isInstanceOf(VatVerificationException.class);
        assertThat(repository.storage).isEmpty();
    }

    @Test
    void createDoesNotStoreWhenRegistryIsUnavailable() {
        doThrow(new VatRegistryUnavailableException("down", new RuntimeException()))
                .when(vatRegistryVerifier).verify(TAX_ID);

        assertThatThrownBy(() -> service.create(request(VALID_AMOUNT, VALID_TERM), ANALYST))
                .isInstanceOf(VatRegistryUnavailableException.class);
        assertThat(repository.storage).isEmpty();
    }

    @Test
    void createSkipsRegistryCallWhenLimitsAreViolated() {
        assertThatThrownBy(() -> service.create(request(MAX_AMOUNT.add(BigDecimal.ONE), VALID_TERM), ANALYST))
                .isInstanceOf(CreditApplicationLimitException.class);

        verify(vatRegistryVerifier, never()).verify(any());
    }

    @Test
    void listUsesDefaultPageSizeAndNewestFirstSort() {
        service.list(new CreditApplicationListRequest(null, null, null, null));

        assertThat(repository.lastQuery).isEqualTo(new CreditApplicationQuery(
                null, 0, DEFAULT_PAGE_SIZE, new ApplicationSort(SortField.CREATED_AT, SortDirection.DESC)));
    }

    @Test
    void listPassesStatusPageSizeAndSortToRepository() {
        service.list(new CreditApplicationListRequest(ApplicationStatus.APPROVED, 2, MAX_PAGE_SIZE, "amount,asc"));

        assertThat(repository.lastQuery).isEqualTo(new CreditApplicationQuery(
                ApplicationStatus.APPROVED, 2, MAX_PAGE_SIZE, new ApplicationSort(SortField.AMOUNT, SortDirection.ASC)));
    }

    @Test
    void listSortDirectionDefaultsToAscendingAndIsCaseInsensitive() {
        service.list(new CreditApplicationListRequest(null, null, null, "amount"));
        assertThat(repository.lastQuery.sort().direction()).isEqualTo(SortDirection.ASC);

        service.list(new CreditApplicationListRequest(null, null, null, "createdAt,DESC"));
        assertThat(repository.lastQuery.sort().direction()).isEqualTo(SortDirection.DESC);
    }

    @Test
    void listRejectsSizeAboveMaximumNegativePageAndUnknownSortTogether() {
        assertThatThrownBy(() -> service.list(
                new CreditApplicationListRequest(null, -1, MAX_PAGE_SIZE + 1, "companyName,asc")))
                .isInstanceOfSatisfying(InvalidListQueryException.class, exception ->
                        assertThat(exception.getViolations())
                                .extracting(FieldViolation::field)
                                .containsExactly(
                                        CreditApplicationService.PAGE_FIELD,
                                        CreditApplicationService.SIZE_FIELD,
                                        CreditApplicationService.SORT_FIELD));
    }

    @Test
    void listRejectsZeroSizeAndBadSortDirection() {
        assertThatThrownBy(() -> service.list(new CreditApplicationListRequest(null, null, 0, "amount,up")))
                .isInstanceOfSatisfying(InvalidListQueryException.class, exception ->
                        assertThat(exception.getViolations())
                                .extracting(FieldViolation::field)
                                .containsExactly(CreditApplicationService.SIZE_FIELD, CreditApplicationService.SORT_FIELD));
    }

    private CreditApplicationRequest request(BigDecimal amount, int termMonths) {
        return new CreditApplicationRequest(COMPANY_NAME, TAX_ID, amount, CreditCurrency.PLN, termMonths);
    }

    private static class StubRepository implements CreditApplicationRepository {

        private final Map<UUID, CreditApplication> storage = new HashMap<>();
        private CreditApplicationQuery lastQuery;

        @Override
        public CreditApplication save(CreditApplication application) {
            storage.put(application.id(), application);
            return application;
        }

        @Override
        public Optional<CreditApplication> findById(UUID id) {
            return Optional.ofNullable(storage.get(id));
        }

        @Override
        public PageResult<CreditApplication> search(CreditApplicationQuery query) {
            lastQuery = query;
            return new PageResult<>(List.of(), query.page(), query.size(), 0);
        }
    }
}
