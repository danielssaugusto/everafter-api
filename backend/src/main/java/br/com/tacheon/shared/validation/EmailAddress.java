package br.com.tacheon.shared.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Locale;

/** E-mail com domínio completo. Use {@link Format#normalize} antes de gravar ou comparar. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = {})
@Size(max = 254, message = "O e-mail é longo demais")
@Pattern(regexp = "[A-Za-z0-9._%+-]{1,64}@(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\\.)+[A-Za-z]{2,63}",
        message = "Informe um e-mail válido")
public @interface EmailAddress {

    String message() default "Informe um e-mail válido";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    final class Format {

        private Format() {
        }

        public static String normalize(String email) {
            return email.toLowerCase(Locale.ROOT);
        }
    }
}
