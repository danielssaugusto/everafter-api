package br.com.tacheon.guest;

import br.com.tacheon.guest.FamilyRepository.GuestCount;
import br.com.tacheon.guest.GuestDtos.FamilyRequest;
import br.com.tacheon.guest.GuestDtos.FamilyResponse;
import br.com.tacheon.guest.GuestDtos.GuestRequest;
import br.com.tacheon.guest.GuestDtos.InviteResponse;
import br.com.tacheon.guest.GuestDtos.SummaryResponse;
import br.com.tacheon.invite.InviteService;
import br.com.tacheon.shared.error.BusinessException;
import br.com.tacheon.shared.error.ErrorCode;
import br.com.tacheon.shared.web.PageResponse;
import br.com.tacheon.shared.web.Texts;
import br.com.tacheon.wedding.Wedding;
import br.com.tacheon.wedding.WeddingAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

@Service
@RequiredArgsConstructor
public class FamilyService {

    private static final int MAX_FAMILIES_PER_WEDDING = 1000;

    private final FamilyRepository familyRepository;
    private final InviteService inviteService;
    private final WeddingAccess weddingAccess;

    @Transactional(readOnly = true)
    public PageResponse<FamilyResponse> search(
            UUID weddingId, UUID userId, String search, RsvpStatus status, Pageable pageable) {
        weddingAccess.requireMember(weddingId, userId);
        String term = search.strip().toLowerCase(Locale.ROOT);
        Page<Family> page = familyRepository.search(weddingId, term, status, pageable);
        Map<UUID, InviteResponse> invites = inviteService.describeAll(page.getContent());
        return PageResponse.of(page, page.getContent().stream()
                .map(family -> FamilyResponse.of(family, invites.get(family.getId())))
                .toList());
    }

    @Transactional(readOnly = true)
    public SummaryResponse summarize(UUID weddingId, UUID userId) {
        weddingAccess.requireMember(weddingId, userId);
        List<GuestCount> counts = familyRepository.countGuests(weddingId);
        return new SummaryResponse(
                familyRepository.countByWeddingId(weddingId),
                total(counts, count -> true),
                total(counts, count -> count.status() == RsvpStatus.CONFIRMED),
                total(counts, count -> count.status() == RsvpStatus.REJECTED),
                total(counts, count -> count.status() == RsvpStatus.PENDING),
                total(counts, confirmed(AgeGroup.ADULT)),
                total(counts, confirmed(AgeGroup.CHILD)),
                total(counts, confirmed(AgeGroup.BABY)));
    }

    /** Toda família já nasce com um convite, pronto para compartilhar. */
    @Transactional
    public FamilyResponse create(UUID weddingId, UUID userId, FamilyRequest request) {
        Wedding wedding = weddingAccess.requireMember(weddingId, userId).getWedding();
        if (familyRepository.countByWeddingId(weddingId) >= MAX_FAMILIES_PER_WEDDING) {
            throw new BusinessException(ErrorCode.LIMIT_REACHED);
        }
        Family family = new Family(wedding);
        apply(family, request);
        familyRepository.saveAndFlush(family);
        return FamilyResponse.of(family, inviteService.createFor(family));
    }

    @Transactional
    public FamilyResponse update(UUID weddingId, UUID familyId, UUID userId, FamilyRequest request) {
        Family family = require(weddingId, familyId, userId);
        apply(family, request);
        familyRepository.saveAndFlush(family); // atribui o id dos novos convidados antes de responder
        return FamilyResponse.of(family, inviteService.describe(family));
    }

    @Transactional
    public void delete(UUID weddingId, UUID familyId, UUID userId) {
        Family family = require(weddingId, familyId, userId);
        inviteService.deleteFor(family);
        familyRepository.delete(family);
    }

    private Family require(UUID weddingId, UUID familyId, UUID userId) {
        weddingAccess.requireMember(weddingId, userId);
        return familyRepository.findByIdAndWeddingId(familyId, weddingId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private static void apply(Family family, FamilyRequest request) {
        family.update(
                request.name().strip(),
                Texts.blankToNull(request.contactEmail()),
                Texts.blankToNull(request.contactPhone()));
        family.replaceGuests(request.guests().stream().map(GuestRequest::toData).toList());
    }

    private static Predicate<GuestCount> confirmed(AgeGroup ageGroup) {
        return count -> count.status() == RsvpStatus.CONFIRMED && count.ageGroup() == ageGroup;
    }

    private static long total(List<GuestCount> counts, Predicate<GuestCount> filter) {
        return counts.stream().filter(filter).mapToLong(GuestCount::total).sum();
    }
}
