package br.com.tacheon.shared.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.Pattern;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Telefone no padrão internacional E.164, por exemplo +5511912345678. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = {})
@Pattern(regexp = "\\+[1-9]\\d{9,14}", message = "Informe um telefone com DDD, por exemplo (11) 91234-5678")
public @interface Phone {

    String message() default "Informe um telefone com DDD, por exemplo (11) 91234-5678";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
