package pl.dchmiela.corporatecredit.creditapplication;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
    static final String PAGE_FIELD = "page";
    static final String SIZE_FIELD = "size";
    static final String SORT_FIELD = "sort";
    static final String PAGE_MESSAGE = "must be zero or greater";
    static final String SORT_MESSAGE = "must be createdAt or amount, optionally followed by ,asc or ,desc";

    private static final int DEFAULT_PAGE = 0;
    private static final int MIN_PAGE_SIZE = 1;
    private static final int MAX_SORT_PARTS = 2;
    private static final String SORT_SEPARATOR = ",";
    private static final ApplicationSort DEFAULT_SORT = new ApplicationSort(SortField.CREATED_AT, SortDirection.DESC);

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

    public CreditApplication create(CreditApplicationRequest request, String createdBy) {
        validateLimits(request);
        vatRegistryVerifier.verify(request.taxId());
        CreditApplication saved = repository.save(toApplication(request, createdBy));
        LOGGER.info("Credit application {} submitted", saved.id());
        return saved;
    }

    public CreditApplication decide(UUID id, DecisionRequest request, String decidedBy) {
        CreditApplication application = get(id);
        verifyFourEyes(application, decidedBy);
        CreditApplication decided = application
                .decide(request.decision().targetStatus(), request.reason(), now());
        CreditApplication saved = repository.save(decided);
        LOGGER.info("Credit application {} decided as {}", saved.id(), saved.status());
        return saved;
    }

    public PageResult<CreditApplication> list(CreditApplicationListRequest request) {
        List<FieldViolation> violations = new ArrayList<>();
        int page = resolvePage(request.page(), violations);
        int size = resolveSize(request.size(), violations);
        ApplicationSort sort = resolveSort(request.sort(), violations);
        if (!violations.isEmpty()) {
            throw new InvalidListQueryException(violations);
        }
        return repository.search(new CreditApplicationQuery(request.status(), page, size, sort));
    }

    public CreditApplication get(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new CreditApplicationNotFoundException(id));
    }

    private void verifyFourEyes(CreditApplication application, String decidedBy) {
        if (application.createdBy().equals(decidedBy)) {
            LOGGER.warn("Credit application {} decision refused, four eyes rule", application.id());
            throw new FourEyesViolationException();
        }
    }

    private int resolvePage(Integer page, List<FieldViolation> violations) {
        if (page == null) {
            return DEFAULT_PAGE;
        }
        if (page < DEFAULT_PAGE) {
            violations.add(new FieldViolation(PAGE_FIELD, PAGE_MESSAGE));
        }
        return page;
    }

    private int resolveSize(Integer size, List<FieldViolation> violations) {
        int maxSize = properties.page().maxSize();
        if (size == null) {
            return properties.page().defaultSize();
        }
        if (size < MIN_PAGE_SIZE || size > maxSize) {
            violations.add(new FieldViolation(SIZE_FIELD, LIMIT_MESSAGE_FORMAT.formatted(MIN_PAGE_SIZE, maxSize)));
        }
        return size;
    }

    private ApplicationSort resolveSort(String sort, List<FieldViolation> violations) {
        if (sort == null || sort.isBlank()) {
            return DEFAULT_SORT;
        }
        String[] parts = sort.split(SORT_SEPARATOR, -1);
        Optional<SortField> field = SortField.fromProperty(parts[0]);
        Optional<SortDirection> direction = parts.length == 1
                ? Optional.of(SortDirection.ASC)
                : SortDirection.fromValue(parts[1]);
        if (parts.length > MAX_SORT_PARTS || field.isEmpty() || direction.isEmpty()) {
            violations.add(new FieldViolation(SORT_FIELD, SORT_MESSAGE));
            return DEFAULT_SORT;
        }
        return new ApplicationSort(field.get(), direction.get());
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

    private CreditApplication toApplication(CreditApplicationRequest request, String createdBy) {
        return new CreditApplication(
                UUID.randomUUID(),
                request.companyName(),
                request.taxId(),
                request.amount(),
                request.currency(),
                request.termMonths(),
                ApplicationStatus.SUBMITTED,
                now(),
                createdBy,
                null,
                null,
                0);
    }

    private Instant now() {
        return Instant.now(clock).truncatedTo(TIME_PRECISION);
    }
}
