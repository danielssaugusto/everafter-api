package br.com.tacheon.account;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface OneTimeTokenRepository extends JpaRepository<OneTimeToken, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<OneTimeToken> findByTokenHashAndPurpose(String tokenHash, TokenPurpose purpose);

    @Modifying
    @Query("delete from OneTimeToken t where t.user = :user and t.purpose = :purpose")
    void deleteByUserAndPurpose(User user, TokenPurpose purpose);

    @Modifying
    @Query("delete from OneTimeToken t where t.expiresAt < :limit")
    void deleteExpiredBefore(Instant limit);
}
