package hu.mik.pte.prog5.zh.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

// A feladat szerint a StudentController a mentesnel is StudentDTO-t kap, ezert itt is van validacio
@Data
@NoArgsConstructor
@Schema(description = "Egy hallgato")
public class StudentDTO {
    @Schema(description = "A hallgato azonositoja", example = "1")
    private Long id;

    @NotBlank(message = "A név nem lehet üres.")
    @Schema(description = "A hallgato neve", example = "Teszt Teodor")
    private String name;

    @NotBlank(message = "Az e-mail cím nem lehet üres.")
    @Email(message = "Érvénytelen e-mail cím.")
    @Schema(description = "A hallgato e-mail cime", example = "test.teodor@mik.pte.demo.hu")
    private String email;
}
