package pl.dchmiela.corporatecredit.creditapplication;

import static org.assertj.core.api.Assertions.assertThat;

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

    private static final UUID ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final Instant CREATED_AT = Instant.parse("2026-01-15T10:00:00.123456Z");
    private static final BigDecimal AMOUNT = new BigDecimal("250000.50");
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

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private CreditApplication application() {
        return new CreditApplication(
                ID, "Acme Sp. z o.o.", "1234567890", AMOUNT,
                CreditCurrency.EUR, 36, ApplicationStatus.SUBMITTED, CREATED_AT);
    }
}
