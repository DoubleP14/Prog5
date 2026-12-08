package hu.mik.pte.prog5.zh.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Schema(description = "Kurzus letrehozasa vagy modositasa")
public class SaveCourseDTO {
    // Mentesnel figyelmen kivul hagyjuk: uj kurzusnal az adatbazis adja, modositasnal az utvonalbol jon
    @Schema(description = "Nem kotelezo, a mentes figyelmen kivul hagyja", example = "1")
    private Long id;

    // 6. feladat: szoveges mezo nem lehet ures
    @NotBlank(message = "A kurzus neve nem lehet üres.")
    @Schema(description = "A kurzus neve", example = "Programozás 5")
    private String name;
}
