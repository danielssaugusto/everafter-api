package br.com.tacheon.shared;

import br.com.tacheon.shared.config.EverAfterProperties;
import br.com.tacheon.shared.config.EverAfterProperties.Security;
import br.com.tacheon.shared.crypto.FieldCipher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FieldCipherTest {

    private final FieldCipher cipher = cipherWithKey((byte) 1);

    private static FieldCipher cipherWithKey(byte fill) {
        byte[] key = new byte[32];
        java.util.Arrays.fill(key, fill);
        String encoded = Base64.getEncoder().encodeToString(key);
        Security security = new Security(encoded, encoded, encoded, null, null, null, true, 5, null, false, null);
        return new FieldCipher(new EverAfterProperties(null, null, null, security));
    }

    @Test
    @DisplayName("recupera o texto e nunca repete o mesmo resultado")
    void roundTrip() {
        String first = cipher.encrypt("+5511912345678");

        assertThat(cipher.decrypt(first)).isEqualTo("+5511912345678");
        assertThat(cipher.encrypt("+5511912345678")).isNotEqualTo(first);
    }

    @Test
    @DisplayName("detecta adulteração e chave errada")
    void detectsTampering() {
        String encrypted = cipher.encrypt("segredo");
        char last = encrypted.charAt(10) == 'A' ? 'B' : 'A';
        String tampered = encrypted.substring(0, 10) + last + encrypted.substring(11);

        assertThatThrownBy(() -> cipher.decrypt(tampered)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> cipherWithKey((byte) 2).decrypt(encrypted)).isInstanceOf(IllegalStateException.class);
    }
}
