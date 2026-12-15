package hu.mik.pte.prog5.volunteer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SaveTaskDTO(@NotBlank(message = "A leírás nem lehet üres.") @Size(max = 255) String description) {
}
