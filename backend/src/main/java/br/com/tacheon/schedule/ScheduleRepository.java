package br.com.tacheon.schedule;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ScheduleRepository extends JpaRepository<ScheduleItem, UUID> {

    List<ScheduleItem> findByWeddingIdOrderByStartsAtAscCreatedAtAsc(UUID weddingId);

    Optional<ScheduleItem> findByIdAndWeddingId(UUID id, UUID weddingId);

    long countByWeddingId(UUID weddingId);
}
