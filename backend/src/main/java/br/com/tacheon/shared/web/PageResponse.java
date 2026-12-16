package br.com.tacheon.shared.web;

import org.springframework.data.domain.Page;

import java.util.List;

/** Contrato de paginação estável, independente da classe interna do Spring Data. */
public record PageResponse<T>(List<T> items, int page, int totalPages, long totalItems) {

    public static <T> PageResponse<T> of(Page<?> page, List<T> items) {
        return new PageResponse<>(items, page.getNumber(), page.getTotalPages(), page.getTotalElements());
    }
}
