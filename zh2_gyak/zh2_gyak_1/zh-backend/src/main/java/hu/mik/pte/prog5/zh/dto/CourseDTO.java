package hu.mik.pte.prog5.zh.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

// A ModelMapper getter/setter es ures konstruktor alapjan dolgozik, ezert @Data + @NoArgsConstructor
@Data
@NoArgsConstructor
@Schema(description = "Egy kurzus")
public class CourseDTO {
    @Schema(description = "A kurzus azonositoja", example = "1")
    private Long id;
    @Schema(description = "A kurzus neve", example = "Munkavédelmi ismeretek")
    private String name;
}
