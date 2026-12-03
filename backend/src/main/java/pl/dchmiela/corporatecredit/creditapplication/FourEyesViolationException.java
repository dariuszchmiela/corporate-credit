package pl.dchmiela.corporatecredit.creditapplication;

public class FourEyesViolationException extends RuntimeException {

    static final String MESSAGE = "A credit application cannot be decided by the person who submitted it";

    public FourEyesViolationException() {
        super(MESSAGE);
    }
}
