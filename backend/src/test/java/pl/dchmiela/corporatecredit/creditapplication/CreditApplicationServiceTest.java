package pl.dchmiela.corporatecredit.creditapplication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CreditApplicationServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");
    private static final BigDecimal MIN_AMOUNT = new BigDecimal("10000");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("5000000");
    private static final int MIN_TERM = 1;
    private static final int MAX_TERM = 120;
    private static final String COMPANY_NAME = "Acme Sp. z o.o.";
    private static final String TAX_ID = "1234567890";
    private static final BigDecimal VALID_AMOUNT = new BigDecimal("250000");
    private static final int VALID_TERM = 36;
    private static final String REASON = "Insufficient collateral";

    private final CreditApplicationService service = new CreditApplicationService(
            new StubRepository(),
            new CreditApplicationProperties(MIN_AMOUNT, MAX_AMOUNT, MIN_TERM, MAX_TERM),
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void createStoresApplicationAsSubmittedWithClockTime() {
        CreditApplication created = service.create(request(VALID_AMOUNT, VALID_TERM));

        assertThat(created.id()).isNotNull();
        assertThat(created.status()).isEqualTo(ApplicationStatus.SUBMITTED);
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.companyName()).isEqualTo(COMPANY_NAME);
        assertThat(created.amount()).isEqualByComparingTo(VALID_AMOUNT);
    }

    @Test
    void getReturnsStoredApplication() {
        CreditApplication created = service.create(request(VALID_AMOUNT, VALID_TERM));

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
        assertThat(service.create(request(MIN_AMOUNT, MIN_TERM))).isNotNull();
        assertThat(service.create(request(MAX_AMOUNT, MAX_TERM))).isNotNull();
    }

    @Test
    void createRejectsAmountBelowMinimum() {
        assertThatThrownBy(() -> service.create(request(MIN_AMOUNT.subtract(BigDecimal.ONE), VALID_TERM)))
                .isInstanceOfSatisfying(CreditApplicationLimitException.class, exception ->
                        assertThat(exception.getViolations())
                                .extracting(FieldViolation::field)
                                .containsExactly(CreditApplicationService.AMOUNT_FIELD));
    }

    @Test
    void createRejectsAmountAboveMaximum() {
        assertThatThrownBy(() -> service.create(request(MAX_AMOUNT.add(BigDecimal.ONE), VALID_TERM)))
                .isInstanceOf(CreditApplicationLimitException.class);
    }

    @Test
    void createReportsBothAmountAndTermViolations() {
        assertThatThrownBy(() -> service.create(request(MAX_AMOUNT.add(BigDecimal.ONE), MAX_TERM + 1)))
                .isInstanceOfSatisfying(CreditApplicationLimitException.class, exception ->
                        assertThat(exception.getViolations())
                                .extracting(FieldViolation::field)
                                .containsExactly(
                                        CreditApplicationService.AMOUNT_FIELD,
                                        CreditApplicationService.TERM_MONTHS_FIELD));
    }

    @Test
    void decideApprovesApplicationAndStampsClockTime() {
        CreditApplication created = service.create(request(VALID_AMOUNT, VALID_TERM));

        CreditApplication decided = service.decide(created.id(), new DecisionRequest(Decision.APPROVE, null));

        assertThat(decided.status()).isEqualTo(ApplicationStatus.APPROVED);
        assertThat(decided.decidedAt()).isEqualTo(NOW);
        assertThat(service.get(created.id())).isEqualTo(decided);
    }

    @Test
    void decideStoresRejectionReason() {
        CreditApplication created = service.create(request(VALID_AMOUNT, VALID_TERM));

        CreditApplication decided = service.decide(created.id(), new DecisionRequest(Decision.REJECT, REASON));

        assertThat(decided.status()).isEqualTo(ApplicationStatus.REJECTED);
        assertThat(decided.decisionReason()).isEqualTo(REASON);
    }

    @Test
    void decideThrowsWhenApplicationIsAlreadyDecided() {
        CreditApplication created = service.create(request(VALID_AMOUNT, VALID_TERM));
        service.decide(created.id(), new DecisionRequest(Decision.APPROVE, null));

        assertThatThrownBy(() -> service.decide(created.id(), new DecisionRequest(Decision.REJECT, REASON)))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void decideThrowsWhenApplicationIsMissing() {
        UUID unknownId = UUID.randomUUID();

        assertThatThrownBy(() -> service.decide(unknownId, new DecisionRequest(Decision.APPROVE, null)))
                .isInstanceOf(CreditApplicationNotFoundException.class);
    }

    private CreditApplicationRequest request(BigDecimal amount, int termMonths) {
        return new CreditApplicationRequest(COMPANY_NAME, TAX_ID, amount, CreditCurrency.PLN, termMonths);
    }

    private static class StubRepository implements CreditApplicationRepository {

        private final Map<UUID, CreditApplication> storage = new HashMap<>();

        @Override
        public CreditApplication save(CreditApplication application) {
            storage.put(application.id(), application);
            return application;
        }

        @Override
        public Optional<CreditApplication> findById(UUID id) {
            return Optional.ofNullable(storage.get(id));
        }
    }
}
