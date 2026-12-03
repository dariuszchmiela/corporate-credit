package pl.dchmiela.corporatecredit.creditapplication;

public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(ApplicationStatus from, ApplicationStatus to) {
        super("Cannot change credit application status from " + from + " to " + to);
    }
}
