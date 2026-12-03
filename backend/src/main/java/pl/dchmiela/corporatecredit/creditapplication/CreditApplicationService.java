package pl.dchmiela.corporatecredit.creditapplication;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pl.dchmiela.corporatecredit.vatregistry.VatRegistryVerifier;

@Service
public class CreditApplicationService {

    static final String AMOUNT_FIELD = "amount";
    static final String TERM_MONTHS_FIELD = "termMonths";
    static final String LIMIT_MESSAGE_FORMAT = "must be between %s and %s";
    static final ChronoUnit TIME_PRECISION = ChronoUnit.MICROS;

    private static final Logger LOGGER = LoggerFactory.getLogger(CreditApplicationService.class);

    private final CreditApplicationRepository repository;
    private final CreditApplicationProperties properties;
    private final Clock clock;
    private final VatRegistryVerifier vatRegistryVerifier;

    public CreditApplicationService(
            CreditApplicationRepository repository,
            CreditApplicationProperties properties,
            Clock clock,
            VatRegistryVerifier vatRegistryVerifier) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
        this.vatRegistryVerifier = vatRegistryVerifier;
    }

    public CreditApplication create(CreditApplicationRequest request) {
        validateLimits(request);
        vatRegistryVerifier.verify(request.taxId());
        CreditApplication saved = repository.save(toApplication(request));
        LOGGER.info("Credit application {} submitted", saved.id());
        return saved;
    }

    public CreditApplication decide(UUID id, DecisionRequest request) {
        CreditApplication decided = get(id)
                .decide(request.decision().targetStatus(), request.reason(), now());
        CreditApplication saved = repository.save(decided);
        LOGGER.info("Credit application {} decided as {}", saved.id(), saved.status());
        return saved;
    }

    public CreditApplication get(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new CreditApplicationNotFoundException(id));
    }

    private void validateLimits(CreditApplicationRequest request) {
        List<FieldViolation> violations = new ArrayList<>();
        if (isAmountOutOfRange(request)) {
            violations.add(new FieldViolation(AMOUNT_FIELD, amountMessage()));
        }
        if (isTermOutOfRange(request)) {
            violations.add(new FieldViolation(TERM_MONTHS_FIELD, termMessage()));
        }
        if (!violations.isEmpty()) {
            LOGGER.warn("Credit application rejected, {} limit violation(s)", violations.size());
            throw new CreditApplicationLimitException(violations);
        }
    }

    private boolean isAmountOutOfRange(CreditApplicationRequest request) {
        return request.amount().compareTo(properties.minAmount()) < 0
                || request.amount().compareTo(properties.maxAmount()) > 0;
    }

    private boolean isTermOutOfRange(CreditApplicationRequest request) {
        return request.termMonths() < properties.minTermMonths()
                || request.termMonths() > properties.maxTermMonths();
    }

    private String amountMessage() {
        return LIMIT_MESSAGE_FORMAT.formatted(properties.minAmount(), properties.maxAmount());
    }

    private String termMessage() {
        return LIMIT_MESSAGE_FORMAT.formatted(properties.minTermMonths(), properties.maxTermMonths());
    }

    private CreditApplication toApplication(CreditApplicationRequest request) {
        return new CreditApplication(
                UUID.randomUUID(),
                request.companyName(),
                request.taxId(),
                request.amount(),
                request.currency(),
                request.termMonths(),
                ApplicationStatus.SUBMITTED,
                now(),
                null,
                null,
                0);
    }

    private Instant now() {
        return Instant.now(clock).truncatedTo(TIME_PRECISION);
    }
}
