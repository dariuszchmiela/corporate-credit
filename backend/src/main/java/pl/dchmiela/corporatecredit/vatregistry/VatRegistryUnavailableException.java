package pl.dchmiela.corporatecredit.vatregistry;

public class VatRegistryUnavailableException extends RuntimeException {

    public VatRegistryUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
