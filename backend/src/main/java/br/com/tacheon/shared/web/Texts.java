package br.com.tacheon.shared.web;

public final class Texts {

    private Texts() {
    }

    /** Remove espaços das pontas e troca texto vazio por {@code null}. */
    public static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
