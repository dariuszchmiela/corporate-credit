package pl.dchmiela.corporatecredit.creditapplication;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = ReasonRequiredForRejectValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ReasonRequiredForReject {

    String message() default "is required when the decision is REJECT";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
