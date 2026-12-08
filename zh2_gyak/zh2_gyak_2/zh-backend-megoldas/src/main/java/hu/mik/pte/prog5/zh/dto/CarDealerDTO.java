package hu.mik.pte.prog5.zh.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@Schema(description = "Egy kereskedés a forgalmazott járműveivel")
public class CarDealerDTO {
    @Schema(description = "A kereskedés azonosítója", example = "1")
    private Long id;
    @Schema(description = "A kereskedés neve", example = "Pécsi Autóház")
    private String name;
    @Schema(description = "A kereskedés címe", example = "7622 Pécs, Rákóczi út 10.")
    private String address;
    @Schema(description = "A forgalmazott járművek")
    private List<VehicleDTO> vehicles;
}
