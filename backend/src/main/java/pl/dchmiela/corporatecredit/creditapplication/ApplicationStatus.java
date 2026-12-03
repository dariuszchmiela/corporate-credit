package pl.dchmiela.corporatecredit.creditapplication;

public enum ApplicationStatus {
    SUBMITTED,
    APPROVED,
    REJECTED;

    public boolean canTransitionTo(ApplicationStatus target) {
        return this == SUBMITTED && (target == APPROVED || target == REJECTED);
    }
}
