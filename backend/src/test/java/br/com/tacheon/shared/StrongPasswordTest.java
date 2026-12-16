package br.com.tacheon.shared;

import br.com.tacheon.shared.validation.StrongPassword;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class StrongPasswordTest {

    private final StrongPassword.Validator validator = new StrongPassword.Validator();

    @ParameterizedTest
    @CsvSource({
            "girassol-azul-42, true",
            "quatro palavras bem soltas, true",
            "curta-9, false",
            "aaaaaaaaaaaaaa, false",
            "minhasenha2026, false",
            "xx123456789xx, false",
    })
    void evaluatesPassword(String password, boolean accepted) {
        assertThat(validator.isValid(password, null)).isEqualTo(accepted);
    }
}
