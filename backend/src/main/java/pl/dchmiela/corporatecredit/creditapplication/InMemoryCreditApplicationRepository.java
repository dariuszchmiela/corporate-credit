package pl.dchmiela.corporatecredit.creditapplication;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryCreditApplicationRepository implements CreditApplicationRepository {

    private final Map<UUID, CreditApplication> storage = new ConcurrentHashMap<>();

    @Override
    public CreditApplication save(CreditApplication application) {
        storage.put(application.id(), application);
        return application;
    }

    @Override
    public Optional<CreditApplication> findById(UUID id) {
        return Optional.ofNullable(storage.get(id));
    }
}
