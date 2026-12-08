package hu.mik.pte.prog5.zh.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Schema(description = "Egy jármű")
public class VehicleDTO {

    @Schema(description = "A jármű azonosítója. Új járműnél üres.", example = "1")
    private Long id;

    @NotBlank(message = "A márka nem lehet üres.")
    @Schema(description = "Márka", example = "Suzuki")
    private String brand;

    @NotBlank(message = "A típus nem lehet üres.")
    @Schema(description = "Típus", example = "Vitara")
    private String model;

    @NotNull(message = "A gyártási év kötelező.")
    @Min(value = 1886, message = "A gyártási év nem lehet 1886 előtti.")
    @Schema(description = "Gyártási év", example = "2021")
    private Integer manufactureYear;

    @NotNull(message = "Az ár kötelező.")
    @Min(value = 0, message = "Az ár nem lehet negatív.")
    @Schema(description = "Ár forintban", example = "7900000")
    private Integer price;
}
