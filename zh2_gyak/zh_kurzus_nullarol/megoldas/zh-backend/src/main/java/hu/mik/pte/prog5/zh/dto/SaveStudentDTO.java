package hu.mik.pte.prog5.zh.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SaveStudentDTO(
        @NotBlank(message = "A név nem lehet üres.") @Size(max = 255) String name,
        @NotBlank(message = "Az e-mail-cím nem lehet üres.")
        @Email(message = "Érvénytelen e-mail-cím.") @Size(max = 255) String email) {
}
