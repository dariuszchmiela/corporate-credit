package pl.dchmiela.corporatecredit.vatregistry;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "credit.vat-registry")
public record VatRegistryProperties(
        @DefaultValue("true") boolean enabled,
        @NotBlank String baseUrl,
        @NotNull ZoneId zone,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout) {
}
