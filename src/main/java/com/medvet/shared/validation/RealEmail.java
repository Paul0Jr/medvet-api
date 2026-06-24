package com.medvet.shared.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = RealEmailValidator.class)
@Target({ ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER })
@Retention(RetentionPolicy.RUNTIME)
public @interface RealEmail {
    String message() default "E-mail inválido ou domínio inexistente";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
