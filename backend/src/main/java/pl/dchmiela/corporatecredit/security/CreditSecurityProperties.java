package pl.dchmiela.corporatecredit.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "credit.security")
public record CreditSecurityProperties(@NotEmpty List<@Valid UserSettings> users) {

    public record UserSettings(
            @NotBlank String username,
            @NotBlank String password,
            @NotEmpty List<Role> roles) {
    }
}
