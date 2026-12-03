package pl.dchmiela.corporatecredit.vatregistry;

import org.springframework.resilience.annotation.ConcurrencyLimit;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

@Component
public class VatRegistryGateway {

    static final String MAX_RETRIES = "${credit.vat-registry.retry.max-retries}";
    static final String RETRY_DELAY = "${credit.vat-registry.retry.delay}";
    static final String RETRY_MULTIPLIER = "${credit.vat-registry.retry.multiplier}";
    static final String CONCURRENCY_LIMIT = "${credit.vat-registry.concurrency-limit}";

    private final VatRegistryClient client;

    public VatRegistryGateway(VatRegistryClient client) {
        this.client = client;
    }

    @Retryable(
            includes = {ResourceAccessException.class, HttpServerErrorException.class},
            maxRetriesString = MAX_RETRIES,
            delayString = RETRY_DELAY,
            multiplierString = RETRY_MULTIPLIER)
    @ConcurrencyLimit(limitString = CONCURRENCY_LIMIT)
    public VatRegistrySearchResponse search(String taxId, String date) {
        return client.searchByNip(taxId, date);
    }
}
