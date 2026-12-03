package pl.dchmiela.corporatecredit.creditapplication;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ReasonRequiredForRejectValidator
        implements ConstraintValidator<ReasonRequiredForReject, DecisionRequest> {

    private static final String REASON_FIELD = "reason";

    @Override
    public boolean isValid(DecisionRequest request, ConstraintValidatorContext context) {
        if (request == null || request.decision() != Decision.REJECT || hasReason(request)) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode(REASON_FIELD)
                .addConstraintViolation();
        return false;
    }

    private boolean hasReason(DecisionRequest request) {
        return request.reason() != null && !request.reason().isBlank();
    }
}
