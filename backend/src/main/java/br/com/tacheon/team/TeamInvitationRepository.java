package br.com.tacheon.team;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamInvitationRepository extends JpaRepository<TeamInvitation, UUID> {

    Optional<TeamInvitation> findByTokenHash(String tokenHash);

    Optional<TeamInvitation> findByWeddingIdAndEmail(UUID weddingId, String email);

    Optional<TeamInvitation> findByIdAndWeddingId(UUID id, UUID weddingId);

    List<TeamInvitation> findByWeddingIdOrderByCreatedAt(UUID weddingId);

    long countByWeddingId(UUID weddingId);
}
