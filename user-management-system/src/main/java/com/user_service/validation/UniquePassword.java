package com.user_service.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = UniquePasswordValidator.class) // points to your validator
@Target({ ElementType.FIELD })
@Retention(RetentionPolicy.RUNTIME)
public @interface UniquePassword {
	String message() default "Password has been used previously, choose a new one";

	Class<?>[] groups() default {};

	Class<? extends Payload>[] payload() default {};
}
