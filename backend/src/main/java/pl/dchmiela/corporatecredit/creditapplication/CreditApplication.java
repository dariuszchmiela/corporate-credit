package pl.dchmiela.corporatecredit.creditapplication;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreditApplication(
        UUID id,
        String companyName,
        String taxId,
        BigDecimal amount,
        CreditCurrency currency,
        int termMonths,
        ApplicationStatus status,
        Instant createdAt,
        String createdBy,
        Instant decidedAt,
        String decisionReason,
        long version) {

    public CreditApplication decide(ApplicationStatus target, String reason, Instant decidedAt) {
        if (!status.canTransitionTo(target)) {
            throw new InvalidStatusTransitionException(status, target);
        }
        return new CreditApplication(
                id, companyName, taxId, amount, currency, termMonths,
                target, createdAt, createdBy, decidedAt, reason, version);
    }
}
