package pl.dchmiela.corporatecredit.creditapplication;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CreditApplicationRequest(
        @NotBlank
        @Size(max = CreditApplicationRequest.COMPANY_NAME_MAX_LENGTH)
        String companyName,

        @NotBlank
        @Pattern(regexp = CreditApplicationRequest.TAX_ID_REGEX, message = CreditApplicationRequest.TAX_ID_MESSAGE)
        String taxId,

        @NotNull
        @Digits(integer = CreditApplicationRequest.AMOUNT_INTEGER_DIGITS,
                fraction = CreditApplicationRequest.AMOUNT_FRACTION_DIGITS)
        BigDecimal amount,

        @NotNull
        CreditCurrency currency,

        @NotNull
        Integer termMonths) {

    public static final int COMPANY_NAME_MAX_LENGTH = 200;
    public static final String TAX_ID_REGEX = "\\d{10}";
    public static final int AMOUNT_INTEGER_DIGITS = 12;
    public static final int AMOUNT_FRACTION_DIGITS = 2;
    public static final String TAX_ID_MESSAGE = "must be exactly 10 digits";
}
