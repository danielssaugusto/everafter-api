package br.com.tacheon.guest;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AgeGroup {
    ADULT("Adulto"),
    CHILD("Criança"),
    BABY("Bebê");

    private final String label;
}
