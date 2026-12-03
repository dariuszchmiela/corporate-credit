package pl.dchmiela.corporatecredit.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "credit.api-docs")
public record ApiDocsProperties(
        @NotBlank String title,
        @NotBlank String description,
        @NotBlank String version) {
}
