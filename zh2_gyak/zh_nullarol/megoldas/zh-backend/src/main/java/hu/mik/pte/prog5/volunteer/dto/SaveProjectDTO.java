package hu.mik.pte.prog5.volunteer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record SaveProjectDTO(
        @NotBlank(message = "A név nem lehet üres.") @Size(max = 255) String name,
        @NotBlank(message = "A helyszín nem lehet üres.") @Size(max = 255) String location,
        @NotNull(message = "A határidő kötelező.") LocalDate deadline,
        @NotNull(message = "A létszám kötelező.")
        @Positive(message = "A létszámnak pozitívnak kell lennie.") Integer maxVolunteers) {
}
