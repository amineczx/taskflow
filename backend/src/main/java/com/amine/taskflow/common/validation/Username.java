package com.amine.taskflow.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** The characters allowed in a username are exactly those a @mention can capture. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = {})
@ReportAsSingleViolation
@Pattern(regexp = "[A-Za-z0-9_.-]{3,30}")
public @interface Username {

    String message() default "doit contenir de 3 à 30 lettres, chiffres, points, tirets ou soulignés";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
