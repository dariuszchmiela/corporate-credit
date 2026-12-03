package pl.dchmiela.corporatecredit.api;

import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import pl.dchmiela.corporatecredit.creditapplication.CreditApplicationLimitException;
import pl.dchmiela.corporatecredit.creditapplication.CreditApplicationNotFoundException;
import pl.dchmiela.corporatecredit.creditapplication.FieldViolation;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    static final String ERRORS_PROPERTY = "errors";
    static final String VALIDATION_DETAIL = "Request validation failed";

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

    @ExceptionHandler(CreditApplicationNotFoundException.class)
    public ProblemDetail handleNotFound(CreditApplicationNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    private ProblemDetail validationProblem(List<FieldViolation> violations) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, VALIDATION_DETAIL);
        problem.setProperty(ERRORS_PROPERTY, violations);
        return problem;
    }
}
