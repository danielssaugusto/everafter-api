package br.com.tacheon.wedding;

public enum WeddingRole {
    GROOM,
    BRIDE,
    ORGANIZER;

    public boolean isCouple() {
        return this != ORGANIZER;
    }
}
