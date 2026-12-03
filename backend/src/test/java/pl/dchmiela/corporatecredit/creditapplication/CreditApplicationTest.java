package pl.dchmiela.corporatecredit.creditapplication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CreditApplicationTest {

    private static final String CREATED_BY = "analyst";
    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:00:00Z");
    private static final Instant DECIDED_AT = Instant.parse("2026-01-16T09:30:00Z");
    private static final String REASON = "Insufficient collateral";

    @ParameterizedTest
    @CsvSource({
            "SUBMITTED, SUBMITTED, false",
            "SUBMITTED, APPROVED, true",
            "SUBMITTED, REJECTED, true",
            "APPROVED, SUBMITTED, false",
            "APPROVED, APPROVED, false",
            "APPROVED, REJECTED, false",
            "REJECTED, SUBMITTED, false",
            "REJECTED, APPROVED, false",
            "REJECTED, REJECTED, false"
    })
    void statusTransitionsAreAllowedOnlyFromSubmittedToDecision(
            ApplicationStatus from, ApplicationStatus to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }

    @Test
    void decideReturnsNewRecordWithDecisionData() {
        CreditApplication submitted = application(ApplicationStatus.SUBMITTED);

        CreditApplication decided = submitted.decide(ApplicationStatus.REJECTED, REASON, DECIDED_AT);

        assertThat(decided.status()).isEqualTo(ApplicationStatus.REJECTED);
        assertThat(decided.decidedAt()).isEqualTo(DECIDED_AT);
        assertThat(decided.decisionReason()).isEqualTo(REASON);
        assertThat(decided.id()).isEqualTo(submitted.id());
        assertThat(submitted.status()).isEqualTo(ApplicationStatus.SUBMITTED);
    }

    @ParameterizedTest
    @CsvSource({"APPROVED, REJECTED", "REJECTED, APPROVED", "APPROVED, APPROVED", "SUBMITTED, SUBMITTED"})
    void decideThrowsForForbiddenTransition(ApplicationStatus from, ApplicationStatus to) {
        CreditApplication application = application(from);

        assertThatThrownBy(() -> application.decide(to, REASON, DECIDED_AT))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    private CreditApplication application(ApplicationStatus status) {
        return new CreditApplication(
                UUID.randomUUID(), "Acme", "1234567890", new BigDecimal("250000"),
                CreditCurrency.PLN, 36, status, CREATED_AT, CREATED_BY, null, null, 0);
    }
}
