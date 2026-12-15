package hu.mik.pte.prog5.eventplanner.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

// 6. feladat: a korlatok az init-db.sql oszlopait kovetik (NOT NULL, VARCHAR(255), capacity > 0)
public record SaveEventDTO(
        @Schema(description = "A rendezvény megnevezése", example = "Docker workshop")
        @NotBlank(message = "A megnevezés nem lehet üres.")
        @Size(max = 255, message = "A megnevezés legfeljebb 255 karakter lehet.")
        String title,

        @Schema(description = "A rendezvény helyszíne", example = "Pécs, PTE MIK")
        @NotBlank(message = "A helyszín nem lehet üres.")
        @Size(max = 255, message = "A helyszín legfeljebb 255 karakter lehet.")
        String location,

        @Schema(description = "A kezdés időpontja", example = "2027-09-10T17:00:00")
        @NotNull(message = "A kezdés időpontja kötelező.")
        LocalDateTime startDate,

        @Schema(description = "Férőhelyek száma", example = "30")
        @NotNull(message = "A kapacitás kötelező.")
        @Positive(message = "A kapacitásnak pozitívnak kell lennie.")
        Integer capacity
) {
}
