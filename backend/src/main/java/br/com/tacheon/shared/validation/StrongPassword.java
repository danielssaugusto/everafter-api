package br.com.tacheon.shared.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;
import java.util.Locale;

/**
 * Segue a linha do NIST SP 800-63B: comprimento vale mais que regras de composição,
 * e senhas previsíveis são recusadas.
 */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = StrongPassword.Validator.class)
public @interface StrongPassword {

    String message() default "Use de 12 a 128 caracteres e evite senhas comuns, sequências e repetições";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<StrongPassword, String> {

        private static final int MIN_LENGTH = 12;
        private static final int MAX_LENGTH = 128;
        private static final int MIN_DISTINCT_CHARACTERS = 6;
        private static final List<String> PREDICTABLE_PARTS = List.of(
                "123456", "654321", "abcdef", "qwerty", "asdfgh", "password", "senha", "everafter", "casamento");

        @Override
        public boolean isValid(String password, ConstraintValidatorContext context) {
            if (password == null || password.length() < MIN_LENGTH || password.length() > MAX_LENGTH) {
                return false;
            }
            String lowerCase = password.toLowerCase(Locale.ROOT);
            return lowerCase.chars().distinct().count() >= MIN_DISTINCT_CHARACTERS
                    && PREDICTABLE_PARTS.stream().noneMatch(lowerCase::contains);
        }
    }
}
