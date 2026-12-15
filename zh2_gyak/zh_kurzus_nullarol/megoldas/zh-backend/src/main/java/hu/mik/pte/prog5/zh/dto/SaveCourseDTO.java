package hu.mik.pte.prog5.zh.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SaveCourseDTO(
        @NotBlank(message = "A kurzus neve nem lehet üres.") @Size(max = 255) String name) {
}
