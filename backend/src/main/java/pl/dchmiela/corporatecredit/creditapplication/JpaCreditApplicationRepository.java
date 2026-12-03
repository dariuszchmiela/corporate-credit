package pl.dchmiela.corporatecredit.creditapplication;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaCreditApplicationRepository implements CreditApplicationRepository {

    private final CreditApplicationJpaRepository jpaRepository;
    private final CreditApplicationMapper mapper;

    public JpaCreditApplicationRepository(
            CreditApplicationJpaRepository jpaRepository,
            CreditApplicationMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public CreditApplication save(CreditApplication application) {
        CreditApplicationEntity saved = jpaRepository.save(mapper.toEntity(application));
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<CreditApplication> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }
}
