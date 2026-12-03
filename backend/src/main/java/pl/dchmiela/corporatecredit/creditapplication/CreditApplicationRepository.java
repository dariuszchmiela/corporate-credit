package pl.dchmiela.corporatecredit.creditapplication;

import java.util.Optional;
import java.util.UUID;

public interface CreditApplicationRepository {

    CreditApplication save(CreditApplication application);

    Optional<CreditApplication> findById(UUID id);
}
