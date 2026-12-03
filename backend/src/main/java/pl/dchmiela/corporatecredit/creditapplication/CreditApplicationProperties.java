package pl.dchmiela.corporatecredit.creditapplication;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "credit.application")
public record CreditApplicationProperties(
        @NotNull BigDecimal minAmount,
        @NotNull BigDecimal maxAmount,
        @Positive int minTermMonths,
        @Positive int maxTermMonths,
        @NotNull @Valid PageSettings page) {

    public record PageSettings(@Positive int defaultSize, @Positive int maxSize) {
    }
}
