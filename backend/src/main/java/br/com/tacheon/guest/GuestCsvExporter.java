package br.com.tacheon.guest;

import br.com.tacheon.audit.AuditService;
import br.com.tacheon.audit.AuditType;
import br.com.tacheon.wedding.WeddingAccess;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Lista de convidados para buffet e cerimonial, em CSV que o Excel em português abre direto. */
@Service
@RequiredArgsConstructor
public class GuestCsvExporter {

    private static final String UTF8_BOM = "﻿";
    private static final String SEPARATOR = ";";
    private static final String LINE_BREAK = "\r\n";
    private static final String FORMULA_STARTERS = "=+-@\t\r";

    private final FamilyRepository familyRepository;
    private final WeddingAccess weddingAccess;
    private final AuditService auditService;

    @Transactional
    public String export(UUID weddingId, UUID userId) {
        weddingAccess.requireMember(weddingId, userId);
        List<Family> families = familyRepository.findAllWithGuests(weddingId);
        auditService.record(AuditType.GUESTS_EXPORTED, userId, weddingId);

        Stream<String> header = Stream.of(
                line("Família", "Convidado", "Faixa etária", "Presença", "Restrições alimentares", "Telefone"));
        Stream<String> rows = families.stream()
                .flatMap(family -> family.getGuests().stream().map(guest -> line(
                        family.getName(), guest.getName(), guest.getAgeGroup().getLabel(),
                        guest.getRsvp().status().getLabel(), guest.getRsvp().dietaryNotes(), family.getContactPhone())));
        return UTF8_BOM + Stream.concat(header, rows).collect(Collectors.joining(LINE_BREAK, "", LINE_BREAK));
    }

    private static String line(String... values) {
        return Stream.of(values).map(GuestCsvExporter::escape).collect(Collectors.joining(SEPARATOR));
    }

    /** O apóstrofo impede que um nome como "=HYPERLINK(...)" seja executado como fórmula na planilha. */
    static String escape(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String safe = FORMULA_STARTERS.indexOf(value.charAt(0)) >= 0 ? "'" + value : value;
        return '"' + safe.replace("\"", "\"\"") + '"';
    }
}
