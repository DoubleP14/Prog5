package hu.mik.pte.prog5.volunteer.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SaveVolunteerDTO(
        @NotBlank(message = "{volunteer.name.notblank}") @Size(max = 255) String name,
        @NotBlank(message = "{volunteer.email.notblank}")
        @Email(message = "{volunteer.email.invalid}") @Size(max = 255) String email,
        @NotBlank(message = "{volunteer.phone.notblank}") @Size(max = 50) String phone) {
}
