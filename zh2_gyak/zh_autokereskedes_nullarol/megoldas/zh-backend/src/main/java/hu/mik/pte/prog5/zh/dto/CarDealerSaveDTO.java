package hu.mik.pte.prog5.zh.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CarDealerSaveDTO(
        @NotBlank(message = "A név nem lehet üres.") @Size(max = 255) String name,
        @NotBlank(message = "A cím nem lehet üres.") @Size(max = 255) String address,
        // A @Valid nelkul a listaban levo jarmuveket NEM ellenorizne
        @NotNull(message = "A járműlista kötelező (üres lista lehet).") List<@Valid VehicleDTO> vehicles) {
}
