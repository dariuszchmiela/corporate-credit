package pl.dchmiela.corporatecredit.creditapplication;

public enum Decision {
    APPROVE(ApplicationStatus.APPROVED),
    REJECT(ApplicationStatus.REJECTED);

    private final ApplicationStatus targetStatus;

    Decision(ApplicationStatus targetStatus) {
        this.targetStatus = targetStatus;
    }

    public ApplicationStatus targetStatus() {
        return targetStatus;
    }
}
