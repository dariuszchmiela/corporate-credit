package pl.dchmiela.corporatecredit.api;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import pl.dchmiela.corporatecredit.creditapplication.CreditApplicationLimitException;
import pl.dchmiela.corporatecredit.creditapplication.CreditApplicationNotFoundException;
import pl.dchmiela.corporatecredit.creditapplication.FieldViolation;
import pl.dchmiela.corporatecredit.creditapplication.FourEyesViolationException;
import pl.dchmiela.corporatecredit.creditapplication.InvalidListQueryException;
import pl.dchmiela.corporatecredit.creditapplication.InvalidStatusTransitionException;
import pl.dchmiela.corporatecredit.vatregistry.VatRegistryUnavailableException;
import pl.dchmiela.corporatecredit.vatregistry.VatVerificationException;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    static final String ERRORS_PROPERTY = "errors";
    static final String VALIDATION_DETAIL = "Request validation failed";
    static final String UNAUTHENTICATED_DETAIL = "Authentication is required";
    static final String ACCESS_DENIED_DETAIL = "You do not have permission to perform this operation";
    static final String BASIC_CHALLENGE = "Basic realm=\"corporate-credit\"";
    static final String REQUESTED_WITH_HEADER = "X-Requested-With";
    static final String XML_HTTP_REQUEST = "XMLHttpRequest";
    static final String CONCURRENT_MODIFICATION_DETAIL = "Credit application was modified concurrently, retry";

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {
        List<FieldViolation> violations = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldViolation(error.getField(), error.getDefaultMessage()))
                .toList();
        return handleExceptionInternal(exception, validationProblem(violations), headers, status, request);
    }

    @ExceptionHandler(CreditApplicationLimitException.class)
    public ProblemDetail handleLimitViolation(CreditApplicationLimitException exception) {
        return validationProblem(exception.getViolations());
    }

    @ExceptionHandler(InvalidListQueryException.class)
    public ProblemDetail handleInvalidListQuery(InvalidListQueryException exception) {
        return validationProblem(exception.getViolations());
    }

    @ExceptionHandler(CreditApplicationNotFoundException.class)
    public ProblemDetail handleNotFound(CreditApplicationNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(InvalidStatusTransitionException.class)
    public ProblemDetail handleInvalidTransition(InvalidStatusTransitionException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleConcurrentModification() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, CONCURRENT_MODIFICATION_DETAIL);
    }

    @ExceptionHandler(FourEyesViolationException.class)
    public ProblemDetail handleFourEyesViolation(FourEyesViolationException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, exception.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleUnauthenticated(HttpServletRequest request) {
        ResponseEntity.BodyBuilder response = ResponseEntity.status(HttpStatus.UNAUTHORIZED);
        if (!XML_HTTP_REQUEST.equals(request.getHeader(REQUESTED_WITH_HEADER))) {
            response.header(HttpHeaders.WWW_AUTHENTICATE, BASIC_CHALLENGE);
        }
        return response.body(ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, UNAUTHENTICATED_DETAIL));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ACCESS_DENIED_DETAIL);
    }

    @ExceptionHandler(VatVerificationException.class)
    public ProblemDetail handleVatVerificationFailure(VatVerificationException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, exception.getMessage());
    }

    @ExceptionHandler(VatRegistryUnavailableException.class)
    public ProblemDetail handleVatRegistryUnavailable(VatRegistryUnavailableException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
    }

    private ProblemDetail validationProblem(List<FieldViolation> violations) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, VALIDATION_DETAIL);
        problem.setProperty(ERRORS_PROPERTY, violations);
        return problem;
    }
}
