package pl.dchmiela.corporatecredit.creditapplication;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
public class JpaCreditApplicationRepository implements CreditApplicationRepository {

    private static final String TIE_BREAKER_PROPERTY = "id";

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

    @Override
    public PageResult<CreditApplication> search(CreditApplicationQuery query) {
        Pageable pageable = PageRequest.of(query.page(), query.size(), toSort(query.sort()));
        Page<CreditApplicationEntity> page = findPage(query, pageable);
        return new PageResult<>(
                page.getContent().stream().map(mapper::toDomain).toList(),
                query.page(),
                query.size(),
                page.getTotalElements());
    }

    private Page<CreditApplicationEntity> findPage(CreditApplicationQuery query, Pageable pageable) {
        if (query.status() == null) {
            return jpaRepository.findAll(pageable);
        }
        return jpaRepository.findByStatus(query.status(), pageable);
    }

    private Sort toSort(ApplicationSort sort) {
        Sort.Direction direction = Sort.Direction.valueOf(sort.direction().name());
        return Sort.by(direction, sort.field().property()).and(Sort.by(TIE_BREAKER_PROPERTY));
    }
}
