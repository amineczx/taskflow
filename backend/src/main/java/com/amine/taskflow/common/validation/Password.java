package com.amine.taskflow.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 8 characters or more, at most 72 bytes (the BCrypt limit), with at least a letter and a digit. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PasswordValidator.class)
public @interface Password {

    String message() default "doit contenir de 8 à 72 caractères, dont au moins une lettre et un chiffre";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
