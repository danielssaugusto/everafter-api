package br.com.tacheon.shared.config;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Base64;

/** Exige uma chave de exatamente 256 bits codificada em Base64. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = Base64Key.Validator.class)
public @interface Base64Key {

    String message() default "deve ser uma chave Base64 de 32 bytes (gere com: java scripts/GerarEnv.java)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<Base64Key, String> {

        private static final int KEY_BYTES = 32;

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            if (value == null) {
                return false;
            }
            try {
                return Base64.getDecoder().decode(value).length == KEY_BYTES;
            } catch (IllegalArgumentException notBase64) {
                return false;
            }
        }
    }
}
