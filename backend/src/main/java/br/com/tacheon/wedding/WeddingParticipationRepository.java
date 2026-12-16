package br.com.tacheon.wedding;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WeddingParticipationRepository extends JpaRepository<WeddingParticipation, UUID> {

    @Query("select p from WeddingParticipation p join fetch p.wedding where p.wedding.id = :weddingId and p.user.id = :userId")
    Optional<WeddingParticipation> findMembership(UUID weddingId, UUID userId);

    @Query("select p from WeddingParticipation p join fetch p.wedding w where p.user.id = :userId order by w.eventDate, w.title")
    List<WeddingParticipation> findByUser(UUID userId);

    @Query("select p from WeddingParticipation p join fetch p.user where p.wedding.id = :weddingId order by p.createdAt")
    List<WeddingParticipation> findTeam(UUID weddingId);

    Optional<WeddingParticipation> findByIdAndWeddingId(UUID id, UUID weddingId);

    boolean existsByWeddingIdAndUserEmail(UUID weddingId, String email);

    long countByUserId(UUID userId);

    long countByWeddingId(UUID weddingId);
}
