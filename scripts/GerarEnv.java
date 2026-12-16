import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Cria o arquivo .env com segredos aleatórios. Rode na raiz do projeto, em qualquer sistema:
 * java scripts/GerarEnv.java
 */
public class GerarEnv {

    private static final SecureRandom RANDOM = new SecureRandom();

    public static void main(String[] args) throws IOException {
        Path target = Path.of(".env");
        if (Files.exists(target)) {
            System.err.println("O arquivo .env já existe e não foi alterado.");
            System.err.println("Trocar ENCRYPTION_KEY torna ilegíveis os dados já gravados no banco.");
            System.exit(1);
        }
        String content = Files.readString(Path.of(".env.example"))
                .replace("<senha-postgres>", password())
                .replace("<senha-dono>", password())
                .replace("<senha-app>", password())
                .replace("<chave-jwt>", key())
                .replace("<chave-criptografia>", key())
                .replace("<chave-links>", key());
        Files.writeString(target, content);
        restrictToOwner(target);
        System.out.println(".env criado. Guarde uma cópia da ENCRYPTION_KEY em um cofre de senhas.");
    }

    private static String key() {
        return Base64.getEncoder().encodeToString(randomBytes(32));
    }

    private static String password() {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes(24));
    }

    private static byte[] randomBytes(int size) {
        byte[] bytes = new byte[size];
        RANDOM.nextBytes(bytes);
        return bytes;
    }

    private static void restrictToOwner(Path file) {
        var asFile = file.toFile();
        asFile.setReadable(false, false);
        asFile.setWritable(false, false);
        asFile.setReadable(true, true);
        asFile.setWritable(true, true);
    }
}
