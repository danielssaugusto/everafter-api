package br.com.tacheon.account;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    /** Serializa tentativas de login da mesma conta para que o contador de falhas não seja burlado em paralelo. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.email = :email")
    Optional<User> findByEmailForUpdate(String email);

    @Query("select count(u) > 0 from User u where u.id = :id and u.active and u.tokenVersion = :tokenVersion")
    boolean isAccessTokenCurrent(UUID id, int tokenVersion);
}
