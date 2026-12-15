package hu.mik.pte.prog5.eventplanner.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SaveParticipantDTO(
        @Schema(description = "A résztvevő neve", example = "Kiss Márta")
        @NotBlank(message = "A név nem lehet üres.")
        @Size(max = 255, message = "A név legfeljebb 255 karakter lehet.")
        String name,

        @Schema(description = "A résztvevő egyedi e-mail-címe", example = "kiss.marta@example.com")
        @NotBlank(message = "Az e-mail-cím nem lehet üres.")
        @Email(message = "Érvénytelen e-mail-cím.")
        @Size(max = 255, message = "Az e-mail-cím legfeljebb 255 karakter lehet.")
        String email,

        @Schema(description = "A résztvevő szervezete", example = "PTE")
        @NotBlank(message = "A szervezet nem lehet üres.")
        @Size(max = 255, message = "A szervezet legfeljebb 255 karakter lehet.")
        String organization
) {
}
