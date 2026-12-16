package br.com.tacheon.guest;

import java.util.UUID;

/** @param id {@code null} para um convidado novo */
public record GuestData(UUID id, String name, AgeGroup ageGroup) {
}
