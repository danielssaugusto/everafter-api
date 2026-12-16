package br.com.tacheon.account;

import br.com.tacheon.account.AccountDtos.ChangePasswordRequest;
import br.com.tacheon.account.AccountDtos.PasswordConfirmation;
import br.com.tacheon.account.AccountDtos.PersonalDataExport;
import br.com.tacheon.account.AccountDtos.UpdateProfileRequest;
import br.com.tacheon.account.AccountDtos.UserResponse;
import br.com.tacheon.security.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final PasswordService passwordService;

    @GetMapping
    UserResponse get(@CurrentUserId UUID userId) {
        return accountService.get(userId);
    }

    @PutMapping
    UserResponse update(@CurrentUserId UUID userId, @Valid @RequestBody UpdateProfileRequest request) {
        return accountService.updateProfile(userId, request);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changePassword(@CurrentUserId UUID userId, @Valid @RequestBody ChangePasswordRequest request) {
        passwordService.change(userId, request.currentPassword(), request.newPassword());
    }

    @GetMapping("/export")
    PersonalDataExport export(@CurrentUserId UUID userId) {
        return accountService.export(userId);
    }

    /** POST em vez de DELETE porque a senha vai no corpo, e corpos em DELETE podem ser descartados por proxies. */
    @PostMapping("/deletion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@CurrentUserId UUID userId, @Valid @RequestBody PasswordConfirmation confirmation) {
        accountService.delete(userId, confirmation.password());
    }
}
