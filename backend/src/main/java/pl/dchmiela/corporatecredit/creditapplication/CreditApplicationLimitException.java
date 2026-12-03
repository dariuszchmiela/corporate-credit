package pl.dchmiela.corporatecredit.creditapplication;

import java.util.List;

public class CreditApplicationLimitException extends RuntimeException {

    private final List<FieldViolation> violations;

    public CreditApplicationLimitException(List<FieldViolation> violations) {
        super("Credit application exceeds configured limits");
        this.violations = List.copyOf(violations);
    }

    public List<FieldViolation> getViolations() {
        return violations;
    }
}
