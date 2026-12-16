package br.com.tacheon.wedding;

import java.time.LocalDate;
import java.time.LocalTime;

public record WeddingDetails(
        String title,
        LocalDate eventDate,
        LocalTime eventTime,
        String venue,
        String address,
        String welcomeText,
        LocalDate rsvpDeadline) {
}
