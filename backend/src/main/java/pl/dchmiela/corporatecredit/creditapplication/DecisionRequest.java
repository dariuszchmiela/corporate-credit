package pl.dchmiela.corporatecredit.creditapplication;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@ReasonRequiredForReject
public record DecisionRequest(
        @NotNull
        Decision decision,

        @Size(max = DecisionRequest.REASON_MAX_LENGTH)
        String reason) {

    public static final int REASON_MAX_LENGTH = 500;
}
