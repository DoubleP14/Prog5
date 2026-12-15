package hu.mik.pte.prog5.volunteer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

// 11. feladat: a {kulcs} a messages*.properties fajlbol jon, a keres nyelven
public record SaveProjectDTO(
        @NotBlank(message = "{project.name.notblank}") @Size(max = 255) String name,
        @NotBlank(message = "{project.location.notblank}") @Size(max = 255) String location,
        @NotNull(message = "{project.deadline.notnull}") LocalDate deadline,
        @NotNull(message = "{project.maxVolunteers.notnull}")
        @Positive(message = "{project.maxVolunteers.positive}") Integer maxVolunteers) {
}
