package pl.dchmiela.corporatecredit.creditapplication;

import java.util.UUID;

public class CreditApplicationNotFoundException extends RuntimeException {

    public CreditApplicationNotFoundException(UUID id) {
        super("Credit application not found: " + id);
    }
}
