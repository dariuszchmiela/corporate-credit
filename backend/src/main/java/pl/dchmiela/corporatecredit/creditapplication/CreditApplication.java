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
        Instant createdAt) {
}
