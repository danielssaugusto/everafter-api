package br.com.tacheon.account;

import br.com.tacheon.shared.crypto.EncryptedStringConverter;
import br.com.tacheon.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.Instant;

@Getter
@Entity
@Table(name = "users")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseEntity {

    private String name;

    @Column(updatable = false)
    private String email;

    private String passwordHash;

    @Convert(converter = EncryptedStringConverter.class)
    private String phone;

    private boolean active = true;
    private Instant emailVerifiedAt;

    /** Gravada em cada token de acesso; incrementar invalida todos os já emitidos. */
    private int tokenVersion;

    private int failedLoginAttempts;
    private Instant lockedUntil;

    public User(String name, String email, String passwordHash, String phone) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.phone = phone;
    }

    public void updateProfile(String newName, String newPhone) {
        this.name = newName;
        this.phone = newPhone;
    }

    /** Um novo cadastro antes da confirmação substitui o anterior, que pode ter sido feito por outra pessoa. */
    public void restartRegistration(String newName, String newPasswordHash, String newPhone) {
        updateProfile(newName, newPhone);
        this.passwordHash = newPasswordHash;
    }

    public boolean isEmailVerified() {
        return emailVerifiedAt != null;
    }

    public void verifyEmail(Instant now) {
        if (!isEmailVerified()) {
            this.emailVerifiedAt = now;
        }
    }

    public void changePassword(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
        unlock();
        invalidateAccessTokens();
    }

    public void invalidateAccessTokens() {
        this.tokenVersion++;
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    /** @return {@code true} quando esta falha acabou de bloquear a conta */
    public boolean registerFailedLogin(int maxAttempts, Duration lockDuration, Instant now) {
        failedLoginAttempts++;
        if (failedLoginAttempts < maxAttempts) {
            return false;
        }
        failedLoginAttempts = 0;
        lockedUntil = now.plus(lockDuration);
        return true;
    }

    public void unlock() {
        failedLoginAttempts = 0;
        lockedUntil = null;
    }
}
