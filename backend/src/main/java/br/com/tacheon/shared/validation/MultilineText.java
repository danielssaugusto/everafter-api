package br.com.tacheon.shared.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.Pattern;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Igual a {@link PlainText}, mas aceita quebras de linha. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = {})
@Pattern(regexp = "(?:[^\\p{Cntrl}\\u202A-\\u202E\\u2066-\\u2069]|[\\r\\n])*+", message = "Use apenas texto simples")
public @interface MultilineText {

    String message() default "Use apenas texto simples";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
