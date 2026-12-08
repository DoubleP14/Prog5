package hu.mik.pte.prog5.zh.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Schema(description = "Hallgato letrehozasa vagy modositasa")
public class SaveStudentDTO {
    @Schema(description = "Nem kotelezo, a mentes figyelmen kivul hagyja", example = "1")
    private Long id;

    @NotBlank(message = "A név nem lehet üres.")
    @Schema(description = "A hallgato neve", example = "Teszt Teodor")
    private String name;

    @NotBlank(message = "Az e-mail cím nem lehet üres.")
    @Email(message = "Érvénytelen e-mail cím.")
    @Schema(description = "A hallgato e-mail cime", example = "test.teodor@mik.pte.demo.hu")
    private String email;
}
