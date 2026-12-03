package pl.dchmiela.corporatecredit.creditapplication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import pl.dchmiela.corporatecredit.PostgresContainerConfiguration;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        PostgresContainerConfiguration.class,
        JpaCreditApplicationRepository.class,
        CreditApplicationMapper.class
})
class JpaCreditApplicationRepositoryTest {

    private static final String CREATED_BY = "analyst";
    private static final UUID ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:00:00.123456Z");
    private static final BigDecimal AMOUNT = new BigDecimal("250000.50");
    private static final Instant DECIDED_AT = Instant.parse("2026-01-16T09:30:00.654321Z");
    private static final String REASON = "Insufficient collateral";
    private static final String SELECT_ENUM_COLUMNS =
            "select currency, status from credit_application where id = ?";

    @Autowired
    private JpaCreditApplicationRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void savedApplicationIsReadBackWithAllFields() {
        CreditApplication application = application();

        repository.save(application);
        flushAndClear();

        assertThat(repository.findById(ID)).contains(application);
    }

    @Test
    void amountKeepsTwoDecimalPlaces() {
        repository.save(application());
        flushAndClear();

        BigDecimal stored = repository.findById(ID).orElseThrow().amount();

        assertThat(stored).isEqualTo(AMOUNT);
        assertThat(stored.scale()).isEqualTo(2);
    }

    @Test
    void enumsAreStoredAsStrings() {
        repository.save(application());
        flushAndClear();

        Map<String, Object> row = jdbcTemplate.queryForMap(SELECT_ENUM_COLUMNS, ID);

        assertThat(row).containsEntry("currency", "EUR").containsEntry("status", "SUBMITTED");
    }

    @Test
    void findByIdReturnsEmptyForUnknownId() {
        Optional<CreditApplication> found = repository.findById(UUID.randomUUID());

        assertThat(found).isEmpty();
    }

    @Test
    void decisionFieldsAreStoredAndVersionIsIncremented() {
        CreditApplication submitted = repository.save(application());
        flushAndClear();

        CreditApplication decided = submitted.decide(ApplicationStatus.REJECTED, REASON, DECIDED_AT);
        repository.save(decided);
        flushAndClear();

        CreditApplication stored = repository.findById(ID).orElseThrow();
        assertThat(stored.status()).isEqualTo(ApplicationStatus.REJECTED);
        assertThat(stored.decidedAt()).isEqualTo(DECIDED_AT);
        assertThat(stored.decisionReason()).isEqualTo(REASON);
        assertThat(stored.version()).isEqualTo(1);
    }

    @Test
    void savingWithStaleVersionThrowsOptimisticLockingFailure() {
        CreditApplication submitted = repository.save(application());
        flushAndClear();
        repository.save(submitted.decide(ApplicationStatus.APPROVED, null, DECIDED_AT));
        flushAndClear();

        CreditApplication staleDecision = submitted.decide(ApplicationStatus.REJECTED, REASON, DECIDED_AT);

        assertThatThrownBy(() -> {
            repository.save(staleDecision);
            flushAndClear();
        }).isInstanceOf(OptimisticLockingFailureException.class);
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private CreditApplication application() {
        return new CreditApplication(
                ID, "Acme Sp. z o.o.", "1234567890", AMOUNT,
                CreditCurrency.EUR, 36, ApplicationStatus.SUBMITTED, CREATED_AT, CREATED_BY, null, null, 0);
    }
}
