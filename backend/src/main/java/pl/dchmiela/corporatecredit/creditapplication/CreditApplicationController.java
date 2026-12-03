package pl.dchmiela.corporatecredit.creditapplication;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.security.Principal;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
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
@Tag(name = "Credit applications")
@RequestMapping(CreditApplicationController.BASE_PATH)
public class CreditApplicationController {

    public static final String BASE_PATH = "/api/v1/credit-applications";
    private static final String ID_PATH = "/{id}";
    public static final String DECISION_PATH = "/{id}/decision";

    private static final Logger LOGGER = LoggerFactory.getLogger(CreditApplicationController.class);

    private final CreditApplicationService service;

    public CreditApplicationController(CreditApplicationService service) {
        this.service = service;
    }

    @Operation(summary = "Submit a credit application",
            description = "Validates the request and limits, verifies the company in the VAT white list and stores the application")
    @ApiResponse(responseCode = "201", description = "Application created, Location header points to it")
    @ApiResponse(responseCode = "400", description = "Invalid request or amount and term outside the configured limits",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Company is missing in the VAT white list or is not an active VAT payer",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "VAT white list is not available, the application is not stored",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<CreditApplicationResponse> create(
            @Valid @RequestBody CreditApplicationRequest request,
            Principal principal) {
        LOGGER.info("Received credit application create request");
        CreditApplicationResponse response = CreditApplicationResponse.from(service.create(request, principal.getName()));
        return ResponseEntity.created(locationOf(response.id())).body(response);
    }

    @Operation(summary = "List credit applications",
            description = "Paginated list with an optional status filter, sortable by createdAt or amount")
    @ApiResponse(responseCode = "200", description = "Page of applications")
    @ApiResponse(responseCode = "400", description = "Invalid status, page, size or sort",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemDetail.class)))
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

    @Operation(summary = "Get a credit application")
    @ApiResponse(responseCode = "200", description = "The application")
    @ApiResponse(responseCode = "404", description = "Application not found",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping(ID_PATH)
    public CreditApplicationResponse get(@PathVariable UUID id) {
        LOGGER.info("Received credit application get request for {}", id);
        return CreditApplicationResponse.from(service.get(id));
    }

    @Operation(summary = "Approve or reject a credit application",
            description = "Only an application in status SUBMITTED can be decided; a rejection requires a reason")
    @ApiResponse(responseCode = "200", description = "The decided application")
    @ApiResponse(responseCode = "400", description = "Invalid decision or missing reason for a rejection",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Application not found",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "The decision maker created the application (four eyes rule) or lacks the APPROVER role",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Application was already decided or modified concurrently",
            content = @Content(mediaType = MediaType.APPLICATION_PROBLEM_JSON_VALUE, schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping(DECISION_PATH)
    public CreditApplicationResponse decide(
            @PathVariable UUID id,
            @Valid @RequestBody DecisionRequest request,
            Principal principal) {
        LOGGER.info("Received credit application decision request for {}", id);
        return CreditApplicationResponse.from(service.decide(id, request, principal.getName()));
    }

    private URI locationOf(UUID id) {
        return ServletUriComponentsBuilder.fromCurrentRequest()
                .path(ID_PATH)
                .buildAndExpand(id)
                .toUri();
    }
}
