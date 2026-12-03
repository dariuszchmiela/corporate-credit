package pl.dchmiela.corporatecredit.creditapplication;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record CreditApplicationResponse(
        UUID id,
        String companyName,
        String taxId,
        BigDecimal amount,
        CreditCurrency currency,
        int termMonths,
        ApplicationStatus status,
        Instant createdAt,
        Instant decidedAt,
        String decisionReason) {

    public static CreditApplicationResponse from(CreditApplication application) {
        return new CreditApplicationResponse(
                application.id(),
                application.companyName(),
                application.taxId(),
                application.amount(),
                application.currency(),
                application.termMonths(),
                application.status(),
                application.createdAt(),
                application.decidedAt(),
                application.decisionReason());
    }
}
