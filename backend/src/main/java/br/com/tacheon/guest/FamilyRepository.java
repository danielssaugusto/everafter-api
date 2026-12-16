package br.com.tacheon.guest;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FamilyRepository extends JpaRepository<Family, UUID> {

    /** {@code locate} em vez de {@code like}: os caracteres % e _ digitados na busca não viram curingas. */
    @Query("""
            select f from Family f
            where f.wedding.id = :weddingId
              and (:search = '' or locate(:search, lower(f.name)) > 0
                   or exists (select 1 from Guest g where g.family = f and locate(:search, lower(g.name)) > 0))
              and (:status is null
                   or exists (select 1 from Guest g where g.family = f and g.rsvp.status = :status))
            order by f.name, f.id
            """)
    Page<Family> search(UUID weddingId, String search, RsvpStatus status, Pageable pageable);

    Optional<Family> findByIdAndWeddingId(UUID id, UUID weddingId);

    @Query("select distinct f from Family f left join fetch f.guests where f.wedding.id = :weddingId order by f.name, f.id")
    List<Family> findAllWithGuests(UUID weddingId);

    long countByWeddingId(UUID weddingId);

    record GuestCount(AgeGroup ageGroup, RsvpStatus status, long total) {
    }

    @Query("""
            select new br.com.tacheon.guest.FamilyRepository$GuestCount(g.ageGroup, g.rsvp.status, count(g))
            from Guest g where g.family.wedding.id = :weddingId
            group by g.ageGroup, g.rsvp.status
            """)
    List<GuestCount> countGuests(UUID weddingId);
}
