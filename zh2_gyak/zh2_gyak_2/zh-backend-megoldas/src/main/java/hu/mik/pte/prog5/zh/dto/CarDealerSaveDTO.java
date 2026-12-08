package hu.mik.pte.prog5.zh.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@Schema(description = "Kereskedés létrehozása vagy módosítása a járműveivel együtt")
public class CarDealerSaveDTO {

    @NotBlank(message = "A név nem lehet üres.")
    @Schema(description = "A kereskedés neve", example = "Pécsi Autóház")
    private String name;

    @NotBlank(message = "A cím nem lehet üres.")
    @Schema(description = "A kereskedés címe", example = "7622 Pécs, Rákóczi út 10.")
    private String address;

    // A @Valid miatt a listaban levo jarmuvek mezoi is ellenorizve lesznek
    @NotNull(message = "A járműlista nem lehet null (üres lista lehet).")
    @Valid
    @Schema(description = "A forgalmazott járművek. Új jármű: id nélkül. Meglévő: az id-jével. Ami kimarad, törlődik.")
    private List<VehicleDTO> vehicles = new ArrayList<>();
}
