package br.com.tacheon.account;

import br.com.tacheon.shared.validation.EmailAddress;
import br.com.tacheon.shared.validation.Phone;
import br.com.tacheon.shared.validation.PlainText;
import br.com.tacheon.shared.validation.StrongPassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Contratos HTTP de conta e autenticação. */
public final class AccountDtos {

    private static final int MAX_PASSWORD = 128;

    private AccountDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Informe seu nome") @Size(max = 100, message = "Use até 100 caracteres") @PlainText String name,
            @NotBlank(message = "Informe seu e-mail") @EmailAddress String email,
            @Phone String phone,
            @NotNull(message = "Crie uma senha") @StrongPassword String password) {

        @Override
        public String toString() {
            return "RegisterRequest[oculto]";
        }
    }

    public record LoginRequest(
            @NotBlank(message = "Informe seu e-mail") @EmailAddress String email,
            @NotBlank(message = "Informe sua senha") @Size(max = MAX_PASSWORD, message = "Senha longa demais") String password) {

        @Override
        public String toString() {
            return "LoginRequest[oculto]";
        }
    }

    public record EmailRequest(@NotBlank(message = "Informe seu e-mail") @EmailAddress String email) {
    }

    public record TokenRequest(@NotBlank @Size(max = 100) String token) {
    }

    public record ResetPasswordRequest(
            @NotBlank @Size(max = 100) String token,
            @NotNull(message = "Crie uma senha") @StrongPassword String newPassword) {

        @Override
        public String toString() {
            return "ResetPasswordRequest[oculto]";
        }
    }

    public record ChangePasswordRequest(
            @NotBlank(message = "Informe a senha atual") @Size(max = MAX_PASSWORD) String currentPassword,
            @NotNull(message = "Crie uma senha") @StrongPassword String newPassword) {

        @Override
        public String toString() {
            return "ChangePasswordRequest[oculto]";
        }
    }

    public record PasswordConfirmation(
            @NotBlank(message = "Informe sua senha") @Size(max = MAX_PASSWORD) String password) {

        @Override
        public String toString() {
            return "PasswordConfirmation[oculto]";
        }
    }

    public record UpdateProfileRequest(
            @NotBlank(message = "Informe seu nome") @Size(max = 100, message = "Use até 100 caracteres") @PlainText String name,
            @Phone String phone) {
    }

    public record UserResponse(UUID id, String name, String email, String phone) {

        public static UserResponse of(User user) {
            return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getPhone());
        }
    }

    public record SessionResponse(String accessToken, long expiresInSeconds, UserResponse user) {
    }

    public record PersonalDataExport(
            Instant exportedAt, UserResponse profile, Instant accountCreatedAt, List<String> weddings) {
    }
}
