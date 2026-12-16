package br.com.tacheon.invite;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InviteRepository extends JpaRepository<Invite, UUID> {

    @Query("select i from Invite i join fetch i.family f join fetch f.wedding where i.tokenHash = :tokenHash")
    Optional<Invite> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invite i where i.tokenHash = :tokenHash")
    Optional<Invite> findByTokenHashForUpdate(String tokenHash);

    @Query("select i from Invite i join fetch i.family f join fetch f.wedding where f.id = :familyId and f.wedding.id = :weddingId")
    Optional<Invite> findByFamily(UUID familyId, UUID weddingId);

    Optional<Invite> findByFamilyId(UUID familyId);

    List<Invite> findByFamilyIdIn(Collection<UUID> familyIds);
}
