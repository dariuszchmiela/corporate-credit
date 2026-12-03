package pl.dchmiela.corporatecredit.creditapplication;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import pl.dchmiela.corporatecredit.api.PageResponse;

@RestController
@RequestMapping(CreditApplicationController.BASE_PATH)
public class CreditApplicationController {

    static final String BASE_PATH = "/api/v1/credit-applications";
    private static final String ID_PATH = "/{id}";
    private static final String DECISION_PATH = "/{id}/decision";

    private static final Logger LOGGER = LoggerFactory.getLogger(CreditApplicationController.class);

    private final CreditApplicationService service;

    public CreditApplicationController(CreditApplicationService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CreditApplicationResponse> create(@Valid @RequestBody CreditApplicationRequest request) {
        LOGGER.info("Received credit application create request");
        CreditApplicationResponse response = CreditApplicationResponse.from(service.create(request));
        return ResponseEntity.created(locationOf(response.id())).body(response);
    }

    @GetMapping
    public PageResponse<CreditApplicationResponse> list(
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort) {
        LOGGER.info("Received credit application list request");
        PageResult<CreditApplication> result = service.list(new CreditApplicationListRequest(status, page, size, sort));
        return PageResponse.from(result, CreditApplicationResponse::from);
    }

    @GetMapping(ID_PATH)
    public CreditApplicationResponse get(@PathVariable UUID id) {
        LOGGER.info("Received credit application get request for {}", id);
        return CreditApplicationResponse.from(service.get(id));
    }

    @PostMapping(DECISION_PATH)
    public CreditApplicationResponse decide(
            @PathVariable UUID id,
            @Valid @RequestBody DecisionRequest request) {
        LOGGER.info("Received credit application decision request for {}", id);
        return CreditApplicationResponse.from(service.decide(id, request));
    }

    private URI locationOf(UUID id) {
        return ServletUriComponentsBuilder.fromCurrentRequest()
                .path(ID_PATH)
                .buildAndExpand(id)
                .toUri();
    }
}
