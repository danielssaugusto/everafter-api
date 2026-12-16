package br.com.tacheon.guest;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RsvpStatus {
    PENDING("Aguardando"),
    CONFIRMED("Confirmado"),
    REJECTED("Não vai");

    private final String label;
}
