package pl.dchmiela.corporatecredit.creditapplication;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class CreditApplicationPropertiesTest {

    private static final String MIN_AMOUNT = "credit.application.min-amount=10000";
    private static final String MAX_AMOUNT = "credit.application.max-amount=5000000";
    private static final String MIN_TERM = "credit.application.min-term-months=1";
    private static final String MAX_TERM = "credit.application.max-term-months=120";
    private static final String DEFAULT_SIZE = "credit.application.page.default-size=20";
    private static final String MAX_SIZE = "credit.application.page.max-size=100";
    private static final String ZERO_MIN_TERM = "credit.application.min-term-months=0";

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfiguration.class);

    @Test
    void contextStartsWhenAllPropertiesAreSet() {
        runner.withPropertyValues(MIN_AMOUNT, MAX_AMOUNT, MIN_TERM, MAX_TERM, DEFAULT_SIZE, MAX_SIZE).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(CreditApplicationProperties.class).minAmount())
                    .isEqualByComparingTo(new BigDecimal("10000"));
        });
    }

    @Test
    void contextFailsWhenMinAmountIsMissing() {
        runner.withPropertyValues(MAX_AMOUNT, MIN_TERM, MAX_TERM, DEFAULT_SIZE, MAX_SIZE)
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void contextFailsWhenMaxAmountIsMissing() {
        runner.withPropertyValues(MIN_AMOUNT, MIN_TERM, MAX_TERM, DEFAULT_SIZE, MAX_SIZE)
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void contextFailsWhenTermIsNotPositive() {
        runner.withPropertyValues(MIN_AMOUNT, MAX_AMOUNT, ZERO_MIN_TERM, MAX_TERM, DEFAULT_SIZE, MAX_SIZE)
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void contextFailsWhenPageSizesAreMissing() {
        runner.withPropertyValues(MIN_AMOUNT, MAX_AMOUNT, MIN_TERM, MAX_TERM)
                .run(context -> assertThat(context).hasFailed());
    }

    @Configuration
    @EnableConfigurationProperties(CreditApplicationProperties.class)
    static class PropertiesConfiguration {
    }
}
