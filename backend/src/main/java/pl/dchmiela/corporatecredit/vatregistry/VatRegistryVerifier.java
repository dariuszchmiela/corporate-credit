package pl.dchmiela.corporatecredit.vatregistry;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Service
public class VatRegistryVerifier {

    static final String ACTIVE_STATUS = "Czynny";
    static final String NOT_ACTIVE_MESSAGE = "Company is not an active VAT payer";
    static final String UNAVAILABLE_MESSAGE = "VAT registry is not available";

    private static final ZoneId REGISTRY_ZONE = ZoneId.of("Europe/Warsaw");
    private static final Logger LOGGER = LoggerFactory.getLogger(VatRegistryVerifier.class);

    private final VatRegistryClient client;
    private final VatRegistryProperties properties;
    private final Clock clock;

    public VatRegistryVerifier(VatRegistryClient client, VatRegistryProperties properties, Clock clock) {
        this.client = client;
        this.properties = properties;
        this.clock = clock;
    }

    public void verify(String taxId) {
        if (!properties.enabled()) {
            LOGGER.debug("VAT registry verification is disabled");
            return;
        }
        VatRegistrySearchResponse response = search(taxId);
        if (!isActiveTaxpayer(response)) {
            LOGGER.warn("VAT registry verification failed: taxpayer is missing or not active");
            throw new VatVerificationException(NOT_ACTIVE_MESSAGE);
        }
    }

    private VatRegistrySearchResponse search(String taxId) {
        String date = LocalDate.now(clock.withZone(REGISTRY_ZONE)).format(DateTimeFormatter.ISO_LOCAL_DATE);
        try {
            return client.searchByNip(taxId, date);
        } catch (RestClientResponseException exception) {
            return handleErrorResponse(exception);
        } catch (RestClientException exception) {
            LOGGER.error("VAT registry call failed: {}", exception.getMessage());
            throw new VatRegistryUnavailableException(UNAVAILABLE_MESSAGE, exception);
        }
    }

    private VatRegistrySearchResponse handleErrorResponse(RestClientResponseException exception) {
        if (exception.getStatusCode().isSameCodeAs(HttpStatus.BAD_REQUEST)) {
            LOGGER.warn("VAT registry rejected the tax id as invalid");
            throw new VatVerificationException(NOT_ACTIVE_MESSAGE);
        }
        LOGGER.error("VAT registry answered with status {}", exception.getStatusCode().value());
        throw new VatRegistryUnavailableException(UNAVAILABLE_MESSAGE, exception);
    }

    private boolean isActiveTaxpayer(VatRegistrySearchResponse response) {
        return response != null
                && response.result() != null
                && response.result().subject() != null
                && ACTIVE_STATUS.equals(response.result().subject().statusVat());
    }
}
