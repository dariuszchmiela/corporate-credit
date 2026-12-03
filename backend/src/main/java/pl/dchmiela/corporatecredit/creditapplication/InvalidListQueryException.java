package pl.dchmiela.corporatecredit.creditapplication;

import java.util.List;

public class InvalidListQueryException extends RuntimeException {

    private final List<FieldViolation> violations;

    public InvalidListQueryException(List<FieldViolation> violations) {
        super("Invalid credit application list query");
        this.violations = List.copyOf(violations);
    }

    public List<FieldViolation> getViolations() {
        return violations;
    }
}
